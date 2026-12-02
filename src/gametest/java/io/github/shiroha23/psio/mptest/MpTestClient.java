package io.github.shiroha23.psio.mptest;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.entity.PsiFlareEntity;
import io.github.shiroha23.psio.item.CellTier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import vazkii.psi.common.core.handler.PlayerDataHandler;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client half of the multiplayer test. The client is started with {@code --quickPlayMultiplayer} and
 * {@code -Dpsio.mpTest=true}; once in the world it drives {@code /psiomp} and compares what it sees with the
 * server's reports: Psi regeneration and cell charge, the synced server config, an in-world charger's synced cell,
 * and a Draw Energy flare. Results go to {@code psio_mp_results.txt} in the client's game directory.
 */
@EventBusSubscriber(modid = Psio.MOD_ID, value = Dist.CLIENT)
public final class MpTestClient {

    /** Value the test script writes into the server config, to prove the server config reaches the client. */
    private static final int EXPECTED_T1_CAPACITY = 12345;
    private static final int REGEN_TICKS = 240;
    private static final int FLARE_TICKS = 160;
    private static final int TIMEOUT_TICKS = 20 * 180;
    private static final String ADDRESS = "localhost:25599";

    private enum Phase { JOINING, SETUP, REGEN, REPORT_REGEN, FLARE, REPORT_FLARE, DONE }

    private static Phase phase = Phase.JOINING;
    private static int ticks;
    private static int phaseTicks;
    private static int lastPsi = -1;
    private static int psiDrops;
    private static boolean flareSeen;
    private static BlockPos machine;
    private static final List<String> results = new ArrayList<>();
    private static boolean failed;

    private static boolean enabled() {
        return Boolean.getBoolean("psio.mpTest");
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!enabled() || phase == Phase.DONE) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (++ticks > TIMEOUT_TICKS) {
            check(false, "timeout", "stuck in phase " + phase);
            finish(mc);
            return;
        }
        if (mc.player == null || mc.getConnection() == null) {
            // --quickPlayMultiplayer can be swallowed by a first-launch screen; connect ourselves if still idle
            if (phase == Phase.JOINING && ticks % 200 == 100 && !(mc.screen instanceof ConnectScreen)
                    && !(mc.screen instanceof ReceivingLevelScreen)) {
                Psio.LOGGER.info("[mp test] connecting from screen {}", mc.screen == null ? "none" : mc.screen.getClass().getSimpleName());
                ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(ADDRESS),
                        new ServerData("Psio test", ADDRESS, ServerData.Type.OTHER), false, null);
            }
            return;
        }
        phaseTicks++;
        switch (phase) {
            case JOINING -> {
                if (phaseTicks > 40) {
                    check(true, "join", "connected as " + mc.player.getGameProfile().getName());
                    command(mc, "setup");
                    next(Phase.SETUP);
                }
            }
            case REGEN -> {
                int psi = PlayerDataHandler.get(mc.player).availablePsi;
                if (lastPsi >= 0 && psi < lastPsi) {
                    psiDrops++;
                }
                lastPsi = psi;
                if (phaseTicks >= REGEN_TICKS) {
                    command(mc, "report");
                    next(Phase.REPORT_REGEN);
                }
            }
            case FLARE -> {
                if (!flareSeen) {
                    for (Entity e : mc.level.entitiesForRendering()) {
                        if (e instanceof PsiFlareEntity) {
                            flareSeen = true;
                            break;
                        }
                    }
                }
                if (phaseTicks >= FLARE_TICKS) {
                    check(flareSeen, "flare_visible", "flare entity reached the client");
                    command(mc, "report");
                    next(Phase.REPORT_FLARE);
                }
            }
            default -> {
            }
        }
    }

    @SubscribeEvent
    public static void onChat(ClientChatReceivedEvent event) {
        if (!enabled()) {
            return;
        }
        String text = event.getMessage().getString();
        if (!text.startsWith("[psiomp] ")) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Map<String, String> kv = parse(text);
        String action = text.substring(9).split(" ")[0];
        if (text.contains(" FAIL")) {
            check(false, action, text);
            finish(mc);
            return;
        }
        switch (phase) {
            case SETUP -> {
                if (!kv.get("inworld").equals("none")) {
                    machine = new BlockPos(Integer.parseInt(kv.get("x")), Integer.parseInt(kv.get("y")), Integer.parseInt(kv.get("z")));
                }
                int clientCap = CellTier.TIER_1.capacity();
                check(clientCap == EXPECTED_T1_CAPACITY && kv.get("capacity").equals(String.valueOf(EXPECTED_T1_CAPACITY)),
                        "config_sync", "tier 1 capacity: server " + kv.get("capacity") + ", client " + clientCap);
                next(Phase.REGEN);
            }
            case REPORT_REGEN -> {
                int sPsi = Integer.parseInt(kv.get("psi"));
                int sCell = Integer.parseInt(kv.get("cell"));
                int cPsi = PlayerDataHandler.get(mc.player).availablePsi;
                PsiCell c = mc.player.getInventory().getItem(0).getCapability(PsioCapabilities.PSI_CELL);
                int cCell = c == null ? -1 : c.getStoredCharge();
                check(sPsi > 0 && sPsi + sCell == MpTestServer.START_CHARGE, "regen_paid_by_cell",
                        "server psi " + sPsi + " + cell " + sCell + " = " + (sPsi + sCell) + " (expected " + MpTestServer.START_CHARGE + ")");
                check(cPsi == sPsi, "regen_psi_synced", "client psi " + cPsi + ", server psi " + sPsi);
                check(cCell == sCell, "cell_charge_synced", "client cell " + cCell + ", server cell " + sCell);
                check(psiDrops == 0, "psi_bar_no_jumps", psiDrops + " times the client Psi went down while regenerating");
                if (machine != null) {
                    int sMachine = Integer.parseInt(kv.get("machine"));
                    int cMachine = -1;
                    if (mc.level.getBlockEntity(machine) instanceof PsiChargerBlockEntity be) {
                        PsiCell mc2 = be.getInputSlot().getStackInSlot(0).getCapability(PsioCapabilities.PSI_CELL);
                        cMachine = mc2 == null ? -1 : mc2.getStoredCharge();
                    }
                    check(sMachine > 0 && cMachine == sMachine, "machine_synced",
                            "in-world charger cell: client " + cMachine + ", server " + sMachine);
                }
                command(mc, "flare");
                next(Phase.FLARE);
            }
            case REPORT_FLARE -> {
                int sPsi = Integer.parseInt(kv.get("psi"));
                int cPsi = PlayerDataHandler.get(mc.player).availablePsi;
                int expected = MpTestServer.FLARE_START_PSI + MpTestServer.FLARE_ENERGY;
                check(sPsi == expected, "flare_delivered", "server psi " + sPsi + " (expected " + expected + ")");
                check(cPsi == sPsi, "flare_psi_synced", "client psi " + cPsi + ", server psi " + sPsi);
                finish(mc);
            }
            default -> {
            }
        }
    }

    private static Map<String, String> parse(String text) {
        Map<String, String> kv = new HashMap<>();
        for (String part : text.split(" ")) {
            int eq = part.indexOf('=');
            if (eq > 0) {
                kv.put(part.substring(0, eq), part.substring(eq + 1));
            }
        }
        return kv;
    }

    private static void command(Minecraft mc, String action) {
        Psio.LOGGER.info("[mp test] -> /psiomp {}", action);
        mc.getConnection().sendCommand("psiomp " + action);
    }

    private static void next(Phase p) {
        phase = p;
        phaseTicks = 0;
    }

    private static void check(boolean ok, String name, String detail) {
        String line = (ok ? "PASS " : "FAIL ") + name + ": " + detail;
        failed |= !ok;
        results.add(line);
        Psio.LOGGER.info("[mp test] {}", line);
    }

    private static void finish(Minecraft mc) {
        phase = Phase.DONE;
        results.add(failed ? "RESULT FAIL" : "RESULT PASS");
        try {
            Files.write(Path.of("psio_mp_results.txt"), results, StandardCharsets.UTF_8);
        } catch (IOException e) {
            Psio.LOGGER.error("[mp test] could not write results", e);
        }
        if (mc.getConnection() != null) {
            mc.getConnection().sendCommand("psiomp stop");
        }
        mc.stop();
    }

    private MpTestClient() {
    }
}
