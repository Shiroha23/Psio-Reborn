package io.github.shiroha23.psio.mptest;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.entity.PsiFlareEntity;
import io.github.shiroha23.psio.item.CellTier;
import io.github.shiroha23.psio.registry.PsioItems;
import io.github.shiroha23.psio.util.PsiPlayerHelper;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;

/**
 * Server half of the multiplayer test ({@code scripts/mp-test.sh}). Registers {@code /psiomp} only when
 * {@code -Dpsio.mpTest=true}. Every action answers with a system message
 * {@code "[psiomp] <action> key=value ..."} that {@link MpTestClient} parses. Lives in the gametest source set.
 */
@EventBusSubscriber(modid = Psio.MOD_ID)
public final class MpTestServer {

    /** Starting charge of the test cell; with no other source, regenerated Psi must come out of it. */
    static final int START_CHARGE = 2000;
    static final int FLARE_ENERGY = 500;
    static final int FLARE_START_PSI = 1000;

    private static BlockPos base = BlockPos.ZERO;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        if (!Boolean.getBoolean("psio.mpTest")) {
            return;
        }
        event.getDispatcher().register(Commands.literal("psiomp")
                .then(Commands.literal("setup").executes(c -> run(c, MpTestServer::setup)))
                .then(Commands.literal("report").executes(c -> run(c, MpTestServer::report)))
                .then(Commands.literal("flare").executes(c -> run(c, MpTestServer::flare)))
                .then(Commands.literal("stop").executes(c -> {
                    reply(c.getSource().getPlayerOrException(), "stop PASS");
                    c.getSource().getServer().halt(false);
                    return Command.SINGLE_SUCCESS;
                })));
        Psio.LOGGER.info("[mp test] /psiomp registered");
    }

    private interface Action {
        String run(ServerPlayer player);
    }

    private static int run(CommandContext<CommandSourceStack> ctx, Action action) {
        ServerPlayer player;
        try {
            player = ctx.getSource().getPlayerOrException();
        } catch (Exception e) {
            return 0;
        }
        String result;
        try {
            result = action.run(player);
        } catch (Exception e) {
            Psio.LOGGER.error("[mp test] action failed", e);
            result = "error FAIL " + e;
        }
        reply(player, result);
        return Command.SINGLE_SUCCESS;
    }

    private static void reply(ServerPlayer player, String text) {
        Psio.LOGGER.info("[mp test] {}", text);
        player.sendSystemMessage(Component.literal("[psiomp] " + text));
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.get(Psio.id(id));
    }

    /** Survival player with no Psi and one charged cell; a Flux Resonator and an in-world charger nearby. */
    private static String setup(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        player.setGameMode(GameType.SURVIVAL);
        base = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-4, 0, -4), base.offset(4, 3, 4))) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }

        var inv = player.getInventory();
        inv.clearContent();
        ItemStack cell = new ItemStack(PsioItems.PSI_CELLS.get(CellTier.TIER_4).get());
        cell.getCapability(PsioCapabilities.PSI_CELL).setCharge(START_CHARGE);
        inv.setItem(0, cell);

        PlayerData data = PlayerDataHandler.get(player);
        data.availablePsi = 0;
        data.regenCooldown = 0;
        data.save();
        PsiPlayerHelper.sync(player);

        // the in-world charger whose cell the client renders; prefer the Cold Light Projector, then the cage
        String inWorld = BuiltInRegistries.BLOCK.containsKey(Psio.id("starlight_resonator")) ? "starlight_resonator"
                : BuiltInRegistries.BLOCK.containsKey(Psio.id("ember_resonator")) ? "ember_resonator" : "none";
        if (!inWorld.equals("none")) {
            BlockPos pos = base.offset(-2, 0, 3);
            level.setBlockAndUpdate(pos, block(inWorld).defaultBlockState());
            if (level.getBlockEntity(pos) instanceof PsiChargerBlockEntity be) {
                be.getInputSlot().insertItem(0, new ItemStack(PsioItems.PSI_CELLS.get(CellTier.TIER_4).get()), false);
            }
            if (inWorld.equals("starlight_resonator")) {
                Fluid fluid = BuiltInRegistries.FLUID.get(ResourceLocation.parse("astralsorcery:liquid_starlight"));
                IFluidHandler tank = level.getCapability(Capabilities.FluidHandler.BLOCK, pos, null);
                if (tank != null) {
                    tank.fill(new FluidStack(fluid, 16000), IFluidHandler.FluidAction.EXECUTE);
                }
            } else {
                var ember = level.getCapability(com.rekindled.embers.api.capabilities.EmbersCapabilities.EMBER_BLOCK_CAPABILITY, pos, null);
                if (ember != null) {
                    ember.addAmount(50000D, true);
                }
            }
        }
        BlockPos flux = base.offset(2, 0, 3);
        level.setBlockAndUpdate(flux, block("flux_resonator").defaultBlockState());

        return "setup PASS inworld=" + inWorld + " x=" + (base.getX() - 2) + " y=" + base.getY() + " z=" + (base.getZ() + 3)
                + " capacity=" + CellTier.TIER_1.capacity();
    }

    /** Server-side truth for the client to compare with its own view. */
    private static String report(ServerPlayer player) {
        PlayerData data = PlayerDataHandler.get(player);
        PsiCell cell = player.getInventory().getItem(0).getCapability(PsioCapabilities.PSI_CELL);
        int machineCharge = -1;
        if (player.level().getBlockEntity(base.offset(-2, 0, 3)) instanceof PsiChargerBlockEntity be) {
            PsiCell c = be.getInputSlot().getStackInSlot(0).getCapability(PsioCapabilities.PSI_CELL);
            machineCharge = c == null ? -1 : c.getStoredCharge();
        }
        return "report PASS psi=" + data.availablePsi + " total=" + data.getTotalPsi()
                + " cell=" + (cell == null ? -1 : cell.getStoredCharge()) + " machine=" + machineCharge;
    }

    /** Takes the cells away (so nothing regenerates) and sends a flare carrying FLARE_ENERGY at the player. */
    private static String flare(ServerPlayer player) {
        player.getInventory().clearContent();
        PlayerData data = PlayerDataHandler.get(player);
        data.availablePsi = FLARE_START_PSI;
        data.regenCooldown = 0;
        data.save();
        PsiPlayerHelper.sync(player);
        BlockPos from = base.offset(2, 0, 3);
        player.serverLevel().addFreshEntity(new PsiFlareEntity(player.serverLevel(), from, player, FLARE_ENERGY));
        return "flare PASS energy=" + FLARE_ENERGY;
    }

    private MpTestServer() {
    }
}
