package io.github.shiroha23.psio.gametest;

import com.breakinblocks.neovitae.api.NeoVitaeAPI;
import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.api.soul.IAnima;
import com.breakinblocks.neovitae.common.fluid.NVFluids;
import com.breakinblocks.neovitae.common.item.IBindable;
import com.leclowndu93150.thaumaturge.content.essentia.jar.AbstractBlockEntityJar;
import com.mojang.authlib.GameProfile;
import io.github.shiroha23.psio.compat.neovitae.BloodResonatorBlockEntity;
import com.rekindled.embers.blockentity.EmberEmitterBlockEntity;
import hellfirepvp.astralsorcery.common.tile.TileChalice;
import velrondevs.botania.api.BotaniaCapabilities;
import velrondevs.botania.api.mana.ManaReceiver;
import velrondevs.botania.common.block.block_entity.mana.ManaSpreaderBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.UUID;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaAccess;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.EssentiaTransportHelper;
import com.rekindled.embers.api.capabilities.EmbersCapabilities;
import com.rekindled.embers.api.power.IEmberCapability;
import hellfirepvp.astralsorcery.common.lib.FluidsAS;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Mod-specific halves of {@link CompatGameTests}. Each method is only called when its mod is loaded.
 */
final class CompatTestHooks {

    static void bloodResonator(GameTestHelper h) {
        CompatGameTests.chargesCell(h, "blood_resonator", pos -> {
            IFluidHandler tank = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
            h.assertTrue(tank != null, "fluid handler");
            int filled = tank.fill(new FluidStack(NVFluids.ESSENTIA_VITAE_SOURCE.get(), 100), IFluidHandler.FluidAction.EXECUTE);
            h.assertValueEqual(filled, 100, "essentia vitae accepted (fluid tag psio:life_essence)");
            h.assertTrue(tank.drain(10, IFluidHandler.FluidAction.SIMULATE).isEmpty(), "tank must not give fluid back");
        }, 1000);
    }

    static void starlightResonator(GameTestHelper h) {
        CompatGameTests.chargesCell(h, "starlight_resonator", pos -> {
            IFluidHandler tank = h.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
            h.assertTrue(tank != null, "fluid handler");
            int filled = tank.fill(FluidsAS.LIQUID_STARLIGHT.stack(100), IFluidHandler.FluidAction.EXECUTE);
            h.assertValueEqual(filled, 100, "liquid starlight accepted (fluid tag psio:liquid_starlight)");
        }, 500);
    }

    static void emberResonator(GameTestHelper h) {
        CompatGameTests.chargesCell(h, "ember_resonator", pos -> {
            IEmberCapability ember = h.getLevel().getCapability(EmbersCapabilities.EMBER_BLOCK_CAPABILITY, pos, Direction.UP);
            h.assertTrue(ember != null, "ember capability");
            ember.addAmount(160D, true);
        }, 250);
    }

    static void essentiaResonator(GameTestHelper h) {
        CompatGameTests.chargesCell(h, "essentia_resonator", pos -> {
            IEssentiaConduit conduit = EssentiaAccess.conduit(h.getLevel(), pos, Direction.UP);
            h.assertTrue(conduit != null, "essentia conduit");
            var potentia = EssentiaTransportHelper.resolve(h.getLevel(), TTAspects.POTENTIA);
            h.assertTrue(conduit.pull(Direction.UP).strength() > 0, "inverter has suction");
            h.assertValueEqual(conduit.insert(potentia, 5, Direction.UP, false), 5, "potentia accepted");
            var ignis = EssentiaTransportHelper.resolve(h.getLevel(), TTAspects.IGNIS);
            h.assertValueEqual(conduit.insert(ignis, 5, Direction.UP, false), 0, "other aspects rejected");
        }, 1000);
    }

    /** Chalice diagonally next to the machine, inside the 3x3x3 test area (outside it, the area's barriers block the view). */
    private static final BlockPos CHALICE = CompatGameTests.POS.north().west();

    private static void placeFilledChalice(GameTestHelper h) {
        h.setBlock(CHALICE, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("astralsorcery", "chalice")));
        TileChalice tile = h.getBlockEntity(CHALICE);
        tile.getTankView().withoutFilters(tank ->
                tank.fill(FluidsAS.LIQUID_STARLIGHT.stack(1000), IFluidHandler.FluidAction.EXECUTE));
        h.assertTrue(tile.getTankFillPercentage() > 0F, "chalice filled");
    }

    static void starlightFromChalice(GameTestHelper h) {
        CompatGameTests.waitsForCharge(h, "starlight_resonator", 1, () -> placeFilledChalice(h));
    }

    /** Like Astral Sorcery's altars, the projector only draws from chalices it can see. */
    static void starlightChaliceNeedsSight(GameTestHelper h) {
        h.setBlock(CompatGameTests.POS, BuiltInRegistries.BLOCK.get(io.github.shiroha23.psio.Psio.id("starlight_resonator")));
        placeFilledChalice(h);
        h.setBlock(CHALICE.above(), net.minecraft.world.level.block.Blocks.STONE); // a lid over the cup
        io.github.shiroha23.psio.blockentity.FluidChargerBlockEntity be = h.getBlockEntity(CompatGameTests.POS);
        h.runAfterDelay(150, () -> {
            h.assertValueEqual(be.getTank().getFluidAmount(), 0, "starlight taken from a covered chalice");
            h.assertValueEqual(be.getPsi(), 0, "Psi made from a covered chalice");
            h.succeed();
        });
    }

    static void bloodFromOrb(GameTestHelper h) {
        ServerPlayer owner = new ServerPlayer(h.getLevel().getServer(), h.getLevel(),
                new GameProfile(UUID.randomUUID(), "psio-orb-owner"), ClientInformation.createDefault());
        ItemStack orb = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("neovitae", "blood_orb_weak")));
        ((IBindable) orb.getItem()).bind(owner, orb);
        IAnima anima = NeoVitaeAPI.getInstance().getAnima(owner.getUUID());
        anima.add(AnimaTicket.create(500), 100000);
        int before = anima.getCurrentEV();
        h.assertTrue(before >= 500, "the owner's network was filled (" + before + ")");
        CompatGameTests.waitsForCharge(h, "blood_resonator", 5000, () -> {
            BloodResonatorBlockEntity be = h.getBlockEntity(CompatGameTests.POS);
            h.assertTrue(be.getOrbSlot().insertItem(0, orb, false).isEmpty(), "orb accepted");
        });
    }

    static void emberFromEmitter(GameTestHelper h) {
        CompatGameTests.waitsForCharge(h, "ember_resonator", 1, () -> {
            BlockPos emitterPos = CompatGameTests.POS.east(3);
            h.setBlock(emitterPos, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("embers", "ember_emitter")));
            // Embers' emitters only fire while powered (redstone control is on by default)
            h.setBlock(emitterPos.east(), net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
            EmberEmitterBlockEntity emitter = h.getBlockEntity(emitterPos);
            emitter.setTargetPosition(h.absolutePos(CompatGameTests.POS), Direction.UP);
            emitter.capability.addAmount(1000D, true);
        });
    }

    static void essentiaFromJar(GameTestHelper h) {
        CompatGameTests.waitsForCharge(h, "essentia_resonator", 2000, () -> {
            BlockPos jar = CompatGameTests.POS.below(); // jars only connect on their top face
            h.setBlock(jar, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("thaumaturge", "jar_normal")));
            AbstractBlockEntityJar tile = h.getBlockEntity(jar);
            tile.setStorageContents(TTAspects.POTENTIA, 10);
            h.assertValueEqual(tile.amount(), 10, "jar filled with potentia");
        });
    }

    static void manaResonator(GameTestHelper h) {
        CompatGameTests.chargesCell(h, "mana_resonator", pos -> {
            ManaReceiver receiver = h.getLevel().getCapability(BotaniaCapabilities.MANA_RECEIVER, pos, Direction.UP);
            h.assertTrue(receiver != null, "mana receiver capability");
            h.assertTrue(receiver.canReceiveManaFromBursts(), "accepts bursts");
            receiver.receiveMana(300);
        }, 500);
    }

    /** A real Mana Spreader, bound to the pedestal, firing bursts into it. */
    static void manaFromSpreader(GameTestHelper h) {
        CompatGameTests.waitsForCharge(h, "mana_resonator", 1, () -> {
            BlockPos spreaderPos = CompatGameTests.POS.north(); // inside the 3x3x3 area
            h.setBlock(spreaderPos, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("botania", "mana_spreader")));
            ManaSpreaderBlockEntity spreader = h.getBlockEntity(spreaderPos);
            ServerPlayer binder = new ServerPlayer(h.getLevel().getServer(), h.getLevel(),
                    new GameProfile(UUID.randomUUID(), "psio-wand"), ClientInformation.createDefault());
            h.assertTrue(spreader.bindTo(binder, ItemStack.EMPTY, h.absolutePos(CompatGameTests.POS), Direction.UP),
                    "spreader bound to the pedestal");
            spreader.receiveMana(1000);
        });
    }

    private CompatTestHooks() {
    }
}
