package io.github.shiroha23.psio.client;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.item.CellTier;
import io.github.shiroha23.psio.registry.PsioBlocks;
import io.github.shiroha23.psio.registry.PsioItems;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.BackupConfirmScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import org.lwjgl.glfw.GLFW;
import vazkii.patchouli.api.PatchouliAPI;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Dev-only visual check ({@code gradlew runVisualTest}): joins a copy of a world, builds a showcase of every Psio
 * block, opens each GUI and book page, saves screenshots to run/screenshots/psio_*.png, then quits.
 * Only active when the {@code psio.visualTest} system property is set. Lives in the gametest source set, so it is
 * never part of the released jar.
 */
@EventBusSubscriber(modid = Psio.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class VisualTestHarness {

    private record Step(int tick, Consumer<Minecraft> action) {
    }

    private final List<Step> steps = new ArrayList<>();
    private int tick = -1;
    private BlockPos base = BlockPos.ZERO;

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        if (Boolean.getBoolean("psio.visualTest")) {
            Psio.LOGGER.info("[visual test] enabled");
            VisualTestHarness harness = new VisualTestHarness();
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> harness.onTick());
        }
    }

    private VisualTestHarness() {
        int t = 40;
        steps.add(new Step(t, mc -> server(mc, this::buildShowcase)));
        steps.add(new Step(t += 120, mc -> shot(mc, "world_front")));
        steps.add(new Step(t += 5, mc -> server(mc, (s, p) -> p.teleportTo(p.serverLevel(),
                base.getX() - 5D, base.getY(), base.getZ() + 3.5D, 0F, 5F))));
        steps.add(new Step(t += 60, mc -> shot(mc, "world_glass_wall")));
        steps.add(new Step(t += 5, mc -> server(mc, (s, p) -> p.teleportTo(p.serverLevel(),
                base.getX() + 0.5D, base.getY() + 1D, base.getZ() + 4.5D, 30F, 30F))));
        steps.add(new Step(t += 60, mc -> shot(mc, "world_glass_small")));
        steps.add(new Step(t += 5, mc -> server(mc, (s, p) -> {
            p.teleportTo(p.serverLevel(), base.getX() + 0.5D, base.getY(), base.getZ() + 1.8D, 0F, 35F);
        })));
        steps.add(new Step(t += 60, mc -> shot(mc, "world_inworld_chargers")));
        for (String machine : List.of("flux_resonator", "blood_resonator", "essentia_resonator")) {
            steps.add(new Step(t += 10, mc -> server(mc, (s, p) -> openMenu(p, machine))));
            steps.add(new Step(t += 30, mc -> hover(mc, 88, 43)));
            steps.add(new Step(t += 20, mc -> shot(mc, "gui_" + machine)));
            steps.add(new Step(t += 5, mc -> hover(mc, 167, 40)));
            steps.add(new Step(t += 10, mc -> shot(mc, "gui_" + machine + "_psibar")));
            steps.add(new Step(t += 5, mc -> hover(mc, 162, 40)));
            steps.add(new Step(t += 10, mc -> shot(mc, "gui_" + machine + "_sourcebar")));
            steps.add(new Step(t += 5, mc -> server(mc, (s, p) -> p.closeContainer())));
        }
        String[][] pages = {
                {"introduction", "0"}, {"cells", "0"}, {"cells", "2"}, {"cells", "4"}, {"cells", "6"},
                {"flux_resonator", "0"}, {"draw_energy", "0"}, {"blood_resonator", "0"},
                {"starlight_resonator", "0"}, {"ember_resonator", "0"}, {"essentia_resonator", "0"},
                {"mana_resonator", "0"},
        };
        for (String[] page : pages) {
            steps.add(new Step(t += 15, mc -> PatchouliAPI.get().openBookEntry(
                    ResourceLocation.fromNamespaceAndPath("psi", "encyclopaedia_psionica"),
                    ResourceLocation.fromNamespaceAndPath("psi", "psio/" + page[0]), Integer.parseInt(page[1]))));
            steps.add(new Step(t += 25, mc -> shot(mc, "book_" + page[0] + "_" + page[1])));
        }
        steps.add(new Step(t += 10, mc -> mc.setScreen(null)));
        steps.add(new Step(t += 20, mc -> {
            Psio.LOGGER.info("[visual test] done");
            mc.stop();
        }));
    }

    private int globalTicks;
    private boolean worldRequested;
    private static final String WORLD = "psio_visual_test";

    private static void openOrCreateWorld(Minecraft mc) {
        if (mc.getLevelSource().levelExists(WORLD)) {
            Psio.LOGGER.info("[visual test] opening existing world {}", WORLD);
            mc.createWorldOpenFlows().openWorld(WORLD, () -> mc.setScreen(new TitleScreen()));
            return;
        }
        Psio.LOGGER.info("[visual test] creating flat world {}", WORLD);
        GameRules rules = new GameRules();
        rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
        rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
        rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
        LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true, rules,
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(0L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                new TitleScreen());
    }
    private String lastScreen = "";

    private void onTick() {
        Minecraft mc = Minecraft.getInstance();
        // safety net: never leave a dev client hanging around
        if (++globalTicks > 20 * 180) {
            Psio.LOGGER.error("[visual test] timed out on screen {}", lastScreen);
            // exit non-zero so CI fails (a normal mc.stop() would exit with 0)
            Runtime.getRuntime().halt(1);
            return;
        }
        String screen = mc.screen == null ? "none" : mc.screen.getClass().getName();
        if (!screen.equals(lastScreen)) {
            lastScreen = screen;
            Psio.LOGGER.info("[visual test] screen: {} ({})", screen, mc.screen == null ? "" : mc.screen.getTitle().getString());
            if (mc.player == null && mc.screen != null) {
                shot(mc, "pre_" + globalTicks);
            }
        }
        // don't let a focus change pause the game mid-test
        mc.options.pauseOnLostFocus = false;
        if (mc.screen instanceof net.minecraft.client.gui.screens.PauseScreen && mc.player != null) {
            mc.setScreen(null);
        }
        // a fresh game directory greets you with the accessibility onboarding screen first: dismiss it
        if (mc.screen instanceof AccessibilityOnboardingScreen onboarding) {
            onboarding.onClose();
        }
        // open (or create) the test world from the title screen, so no prepared save is needed (e.g. on CI)
        if (mc.screen instanceof TitleScreen && mc.level == null && !worldRequested) {
            worldRequested = true;
            openOrCreateWorld(mc);
        }
        // a world with experimental settings asks whether to make a backup first: skip that
        if (mc.screen instanceof BackupConfirmScreen confirm && globalTicks % 20 == 0) {
            for (var child : confirm.children()) {
                if (child instanceof Button button && button.getMessage().getContents() instanceof TranslatableContents tc
                        && tc.getKey().equals("selectWorld.backupJoinSkipButton")) {
                    button.onPress();
                    break;
                }
            }
        }
        if (mc.player == null || mc.getSingleplayerServer() == null) {
            return;
        }
        tick++;
        for (Step step : steps) {
            if (step.tick == tick) {
                try {
                    step.action.accept(mc);
                } catch (Exception e) {
                    Psio.LOGGER.error("[visual test] step at tick {} failed", tick, e);
                }
            }
        }
    }

    private interface ServerAction {
        void run(MinecraftServer server, ServerPlayer player);
    }

    private static void server(Minecraft mc, ServerAction action) {
        MinecraftServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer player = server.getPlayerList().getPlayers().getFirst();
            action.run(server, player);
        });
    }

    private static void look(ServerPlayer p, float yaw, float pitch) {
        p.teleportTo(p.serverLevel(), p.getX(), p.getY(), p.getZ(), yaw, pitch);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "psio_" + name + ".png", mc.getMainRenderTarget(),
                msg -> Psio.LOGGER.info("[visual test] {}", msg.getString()));
    }

    /** Moves the mouse to a point given in the 176x166 container's GUI coordinates. */
    private static void hover(Minecraft mc, int guiX, int guiY) {
        double scale = mc.getWindow().getGuiScale();
        int left = (mc.getWindow().getGuiScaledWidth() - 176) / 2;
        int top = (mc.getWindow().getGuiScaledHeight() - 166) / 2;
        double x = (left + guiX) * scale;
        double y = (top + guiY) * scale;
        long window = mc.getWindow().getWindow();
        GLFW.glfwSetCursorPos(window, x, y);
        try {
            var onMove = mc.mouseHandler.getClass().getDeclaredMethod("onMove", long.class, double.class, double.class);
            onMove.setAccessible(true);
            onMove.invoke(mc.mouseHandler, window, x, y);
        } catch (ReflectiveOperationException e) {
            Psio.LOGGER.warn("[visual test] could not move the mouse", e);
        }
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(Psio.id(id));
    }

    private void buildShowcase(MinecraftServer server, ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        player.setGameMode(GameType.CREATIVE);
        level.setDayTime(6000);
        level.setWeatherParameters(6000, 0, false, false);
        base = player.blockPosition();

        // clear a room and lay a floor
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-8, 0, -2), base.offset(8, 6, 10))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-8, -1, -2), base.offset(8, -1, 10))) {
            level.setBlockAndUpdate(pos, Blocks.SMOOTH_STONE.defaultBlockState());
        }

        // the five chargers in a row, each with a half-charged cell
        String[] machines = {"flux_resonator", "blood_resonator", "starlight_resonator", "ember_resonator", "essentia_resonator", "mana_resonator"};
        for (int i = 0; i < machines.length; i++) {
            Block block = block(machines[i]);
            if (block == Blocks.AIR) {
                continue;
            }
            BlockPos pos = base.offset(-4 + i * 2, 0, 4);
            level.setBlockAndUpdate(pos, block.defaultBlockState());
            if (level.getBlockEntity(pos) instanceof PsiChargerBlockEntity be) {
                ItemStack cell = new ItemStack(PsioItems.PSI_CELLS.get(CellTier.TIER_2).get());
                PsiCell c = cell.getCapability(PsioCapabilities.PSI_CELL);
                boolean inWorld = machines[i].equals("starlight_resonator") || machines[i].equals("ember_resonator")
                        || machines[i].equals("mana_resonator");
                c.setCharge(inWorld ? c.getMaxCharge() / 2 : c.getMaxCharge());
                be.getInputSlot().insertItem(0, cell, false);
            }
        }
        fill(level, base.offset(0, 0, 4), "astralsorcery:liquid_starlight", 2000);
        fill(level, base.offset(-2, 0, 4), "neovitae:essentia_vitae_source", 2000);
        var energy = level.getCapability(Capabilities.EnergyStorage.BLOCK, base.offset(-4, 0, 4), null);
        if (energy != null) {
            for (int i = 0; i < 12; i++) {
                energy.receiveEnergy(Integer.MAX_VALUE, false); // input is rate-limited per call
            }
        }

        // Psi glass: a 4x3 wall, a 2x2 column pair and a lone block, to show connected textures
        BlockState glass = PsioBlocks.PSI_GLASS.get().defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-7, 0, 7), base.offset(-4, 2, 7))) {
            level.setBlockAndUpdate(pos, glass);
        }
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-2, 0, 7), base.offset(-1, 1, 8))) {
            level.setBlockAndUpdate(pos, glass);
        }
        level.setBlockAndUpdate(base.offset(1, 0, 7), glass);

        // hotbar: cells at various charges, to show their bars
        var inv = player.getInventory();
        inv.clearContent();
        int slot = 0;
        for (CellTier tier : CellTier.values()) {
            ItemStack cell = new ItemStack(PsioItems.PSI_CELLS.get(tier).get());
            cell.getCapability(PsioCapabilities.PSI_CELL).setCharge(cell.getCapability(PsioCapabilities.PSI_CELL).getMaxCharge() * (slot + 1) / 5);
            inv.setItem(slot++, cell);
        }
        inv.setItem(slot++, new ItemStack(PsioItems.PSI_HYPOSTIM.get()));
        inv.setItem(slot++, new ItemStack(PsioItems.CREATIVE_CELL.get()));
        inv.setItem(slot, new ItemStack(PsioItems.PSI_GLASS.get()));

        player.teleportTo(level, base.getX() + 0.5D, base.getY(), base.getZ() - 1.5D, 0F, 20F);
    }

    private static void fill(ServerLevel level, BlockPos pos, String fluidId, int amount) {
        Fluid fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse(fluidId));
        IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
        if (tank != null && fluid != null) {
            tank.fill(new FluidStack(fluid, amount), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    private void openMenu(ServerPlayer player, String machine) {
        int index = List.of("flux_resonator", "blood_resonator", "starlight_resonator", "ember_resonator", "essentia_resonator", "mana_resonator").indexOf(machine);
        BlockPos pos = base.offset(-4 + index * 2, 0, 4);
        if (player.level().getBlockEntity(pos) instanceof MenuProvider provider) {
            player.openMenu(provider, pos);
        } else {
            Psio.LOGGER.warn("[visual test] no menu at {} for {}", pos, machine);
        }
    }
}
