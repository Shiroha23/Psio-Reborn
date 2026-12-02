package io.github.shiroha23.psio.gametest;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsiProvider;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.item.CellTier;
import io.github.shiroha23.psio.registry.PsioItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.function.Consumer;

/**
 * Tests for the optional generators. Each test passes trivially when its mod is not installed; run with
 * {@code gradlew runGameTestServer -PwithMagic} to exercise them for real. The mod-specific code lives in
 * {@link CompatTestHooks} so this class never loads another mod's classes.
 */
@GameTestHolder(Psio.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CompatGameTests {

    static final BlockPos POS = new BlockPos(1, 1, 1);

    private static void ifLoaded(GameTestHelper h, String modId, String block, Consumer<GameTestHelper> test) {
        if (!ModList.get().isLoaded(modId) || !BuiltInRegistries.BLOCK.containsKey(Psio.id(block))) {
            h.succeed();
            return;
        }
        test.accept(h);
    }

    /** Places the generator, lets {@code feed} add some source resource, inserts an empty cell and waits for it. */
    static void chargesCell(GameTestHelper h, String block, Consumer<BlockPos> feed, int expectedCharge) {
        h.setBlock(POS, BuiltInRegistries.BLOCK.get(Psio.id(block)));
        BlockPos abs = h.absolutePos(POS);
        h.assertTrue(h.getLevel().getCapability(PsioCapabilities.PSI_PROVIDER, abs, null) != null, "Psi provider");
        feed.accept(abs);
        PsiChargerBlockEntity be = h.getBlockEntity(POS);
        be.getInputSlot().insertItem(0, new ItemStack(PsioItems.PSI_CELLS.get(CellTier.TIER_1).get()), false);
        h.succeedWhen(() -> {
            PsiCell cell = be.getInputSlot().getStackInSlot(0).getCapability(PsioCapabilities.PSI_CELL);
            h.assertTrue(cell != null, "cell still in slot");
            h.assertValueEqual(cell.getStoredCharge(), expectedCharge, block + " cell charge");
            PsiProvider provider = h.getLevel().getCapability(PsioCapabilities.PSI_PROVIDER, abs, null);
            h.assertValueEqual(provider.getPsiEnergy(), 0, "buffer emptied into the cell");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void bloodResonator(GameTestHelper h) {
        // 100 EV * 10 = 1000 Psi
        ifLoaded(h, "neovitae", "blood_resonator", CompatTestHooks::bloodResonator);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void starlightResonator(GameTestHelper h) {
        // 100 mB * 5 = 500 Psi
        ifLoaded(h, "astralsorcery", "starlight_resonator", CompatTestHooks::starlightResonator);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void emberResonator(GameTestHelper h) {
        // 160 ember * 25/16 = 250 Psi
        ifLoaded(h, "embers", "ember_resonator", CompatTestHooks::emberResonator);
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void essentiaResonator(GameTestHelper h) {
        // 5 potentia * 200 = 1000 Psi
        ifLoaded(h, "thaumaturge", "essentia_resonator", CompatTestHooks::essentiaResonator);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void starlightFromChalice(GameTestHelper h) {
        ifLoaded(h, "astralsorcery", "starlight_resonator", CompatTestHooks::starlightFromChalice);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void starlightChaliceNeedsSight(GameTestHelper h) {
        ifLoaded(h, "astralsorcery", "starlight_resonator", CompatTestHooks::starlightChaliceNeedsSight);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void bloodFromOrb(GameTestHelper h) {
        ifLoaded(h, "neovitae", "blood_resonator", CompatTestHooks::bloodFromOrb);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void emberFromEmitter(GameTestHelper h) {
        ifLoaded(h, "embers", "ember_resonator", CompatTestHooks::emberFromEmitter);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void essentiaFromJar(GameTestHelper h) {
        ifLoaded(h, "thaumaturge", "essentia_resonator", CompatTestHooks::essentiaFromJar);
    }

    /** Places a generator with an empty cell and waits until the cell holds at least {@code minCharge}. */
    static void waitsForCharge(GameTestHelper h, String block, int minCharge, Runnable setup) {
        h.setBlock(POS, BuiltInRegistries.BLOCK.get(Psio.id(block)));
        PsiChargerBlockEntity be = h.getBlockEntity(POS);
        be.getInputSlot().insertItem(0, new ItemStack(PsioItems.PSI_CELLS.get(CellTier.TIER_1).get()), false);
        setup.run();
        h.succeedWhen(() -> {
            PsiCell cell = be.getInputSlot().getStackInSlot(0).getCapability(PsioCapabilities.PSI_CELL);
            h.assertTrue(cell != null && cell.getStoredCharge() >= minCharge,
                    block + " cell charge " + (cell == null ? -1 : cell.getStoredCharge()) + " < " + minCharge);
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void manaResonator(GameTestHelper h) {
        // 300 mana * 5/3 = 500 Psi
        ifLoaded(h, "botania", "mana_resonator", CompatTestHooks::manaResonator);
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void manaFromSpreader(GameTestHelper h) {
        ifLoaded(h, "botania", "mana_resonator", CompatTestHooks::manaFromSpreader);
    }

    @GameTest(template = "empty")
    public static void generatorRecipesLoaded(GameTestHelper h) {
        var rm = h.getLevel().getServer().getRecipeManager();
        String[][] expected = {
                {"neovitae", "blood_resonator", "blood_resonator"},
                {"embers", "ember_resonator", PsioGameTests.silverPresent() ? "ember_resonator" : "ember_resonator_iron"},
                {"astralsorcery", "starlight_resonator", "starlight_resonator"},
                {"thaumaturge", "essentia_resonator", "essentia_resonator"},
                {"botania", "mana_resonator", "mana_resonator"},
        };
        for (String[] e : expected) {
            boolean present = ModList.get().isLoaded(e[0]) && BuiltInRegistries.BLOCK.containsKey(Psio.id(e[1]));
            h.assertValueEqual(rm.byKey(Psio.id(e[2])).isPresent(), present, "recipe psio:" + e[2]);
        }
        h.succeed();
    }

    private CompatGameTests() {
    }
}
