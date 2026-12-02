package io.github.shiroha23.psio.gametest;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.PsioStartupConfig;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsiProvider;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.FluxResonatorBlockEntity;
import io.github.shiroha23.psio.item.CellTier;
import io.github.shiroha23.psio.item.PsiHypoStimItem;
import io.github.shiroha23.psio.registry.PsioBlocks;
import io.github.shiroha23.psio.registry.PsioItems;
import io.github.shiroha23.psio.util.CellInventory;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import com.mojang.authlib.GameProfile;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.cad.RegenPsiEvent;
import vazkii.psi.api.event.PsiEvents;
import vazkii.psi.common.core.handler.PlayerData;
import vazkii.psi.common.core.handler.PlayerDataHandler;

import java.util.List;
import java.util.UUID;

/**
 * Run with {@code gradlew runGameTestServer}. These only run when the "psio" game test namespace is enabled.
 */
@GameTestHolder(Psio.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PsioGameTests {

    private static final String EMPTY = "empty";

    private static PsiCell cell(GameTestHelper h, ItemStack stack) {
        PsiCell cell = stack.getCapability(PsioCapabilities.PSI_CELL);
        h.assertTrue(cell != null, "no Psi cell capability on " + stack);
        return cell;
    }

    private static ItemStack charged(CellTier tier, int charge) {
        ItemStack stack = new ItemStack(PsioItems.PSI_CELLS.get(tier).get());
        stack.getCapability(PsioCapabilities.PSI_CELL).setCharge(charge);
        return stack;
    }

    @GameTest(template = EMPTY)
    public static void cellChargeRoundTrip(GameTestHelper h) {
        ItemStack stack = new ItemStack(PsioItems.PSI_CELLS.get(CellTier.TIER_1).get());
        PsiCell c = cell(h, stack);
        h.assertValueEqual(c.getStoredCharge(), 0, "fresh cell charge");
        h.assertValueEqual(c.getMaxCharge(), 80000, "tier 1 capacity");
        h.assertValueEqual(c.injectCharge(100, false), 100, "injected");
        h.assertValueEqual(c.extractCharge(30, true), 30, "simulated extract");
        h.assertValueEqual(c.getStoredCharge(), 100, "charge after simulation");
        h.assertValueEqual(c.extractCharge(30, false), 30, "extracted");
        h.assertValueEqual(cell(h, stack).getStoredCharge(), 70, "charge after extract");
        h.assertValueEqual(c.injectCharge(Integer.MAX_VALUE, false), 80000 - 70, "fill to capacity");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void hypostimIsConsumed(GameTestHelper h) {
        ItemStack stack = new ItemStack(PsioItems.PSI_HYPOSTIM.get());
        PsiCell c = cell(h, stack);
        int cap = PsiHypoStimItem.capacity();
        h.assertValueEqual(c.getStoredCharge(), cap, "fresh stim is full");
        h.assertFalse(c.canReceiveCharge(), "stim must not be rechargeable");
        h.assertValueEqual(c.extractCharge(cap - 5, false), cap - 5, "partial draw");
        h.assertValueEqual(cell(h, stack).getStoredCharge(), 5, "remaining");
        h.assertValueEqual(c.extractCharge(100, false), 5, "final draw");
        h.assertTrue(stack.isEmpty(), "stim should be used up");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void creativeCellIsInfinite(GameTestHelper h) {
        PsiCell c = cell(h, new ItemStack(PsioItems.CREATIVE_CELL.get()));
        h.assertValueEqual(c.extractCharge(1_000_000, false), 1_000_000, "creative draw");
        h.assertFalse(c.canReceiveCharge(), "creative cell is not rechargeable");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void drainAcrossInventory(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(3, charged(CellTier.TIER_1, 150));
        player.getInventory().setItem(7, charged(CellTier.TIER_2, 150));
        h.assertValueEqual(CellInventory.drain(player, 200, true), 200, "simulated drain");
        h.assertValueEqual(CellInventory.drain(player, 200, false), 200, "drain");
        int left = cell(h, player.getInventory().getItem(3)).getStoredCharge()
                + cell(h, player.getInventory().getItem(7)).getStoredCharge();
        h.assertValueEqual(left, 100, "charge left across both cells");
        h.assertValueEqual(CellInventory.drain(player, 500, false), 100, "drain more than available");
        h.succeed();
    }

    private static RegenPsiEvent fireRegen(Player player) {
        PlayerData data = PlayerDataHandler.get(player);
        data.availablePsi = 0;
        data.regenCooldown = 0;
        return PsiEvents.post(new RegenPsiEvent(player, data, ItemStack.EMPTY));
    }

    @GameTest(template = EMPTY)
    public static void regenIsPaidByCells(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, charged(CellTier.TIER_1, 1000));

        RegenPsiEvent event = fireRegen(player);
        int regen = event.getPlayerRegen();
        h.assertTrue(regen > 0, "player should regenerate when carrying a charged cell");
        h.assertValueEqual(cell(h, player.getInventory().getItem(0)).getStoredCharge(), 1000 - regen,
                "cell must pay for exactly the regenerated Psi");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void noCellsMeansNoRegen(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        PlayerDataHandler.get(player).overflowed = true;
        RegenPsiEvent event = fireRegen(player);
        h.assertValueEqual(event.getPlayerRegen(), 0, "regen without cells");
        h.assertValueEqual(event.getCadRegen(), 0, "CAD regen without cells");
        h.assertFalse(event.willHealOverflow(), "overflow must not heal for free");
        h.assertValueEqual(event.getRegenCooldown(), 20, "cooldown when empty");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void rechargeableCellsDrainBeforeStimulators(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.getInventory().setItem(0, new ItemStack(PsioItems.PSI_HYPOSTIM.get()));
        player.getInventory().setItem(5, charged(CellTier.TIER_1, 100));
        h.assertValueEqual(CellInventory.drain(player, 60, false), 60, "drained");
        h.assertValueEqual(cell(h, player.getInventory().getItem(5)).getStoredCharge(), 40, "cell used first");
        h.assertValueEqual(cell(h, player.getInventory().getItem(0)).getStoredCharge(), PsiHypoStimItem.capacity(),
                "stimulator untouched");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void chargeChangeDoesNotReequip(GameTestHelper h) {
        ItemStack a = charged(CellTier.TIER_1, 100);
        ItemStack b = charged(CellTier.TIER_1, 90);
        h.assertFalse(a.getItem().shouldCauseReequipAnimation(a, b, false), "charge change must not re-equip");
        h.assertTrue(a.getItem().shouldCauseReequipAnimation(a, b, true), "slot change still re-equips");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void automationOnlyTakesFullCells(GameTestHelper h) {
        if (!PsioBlocks.FLUX_RESONATOR.isBound()) {
            h.succeed(); // content disabled in psio-startup.toml
            return;
        }
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, PsioBlocks.FLUX_RESONATOR.get());
        FluxResonatorBlockEntity be = h.getBlockEntity(pos);
        var handler = h.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, h.absolutePos(pos), null);
        be.getInputSlot().insertItem(0, charged(CellTier.TIER_1, 100), false);
        h.assertTrue(handler.extractItem(0, 1, true).isEmpty(), "half-charged cell must stay");
        cell(h, be.getInputSlot().getStackInSlot(0)).setCharge(Integer.MAX_VALUE);
        h.assertFalse(handler.extractItem(0, 1, true).isEmpty(), "full cell can be taken");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void creativeRegeneratesFreely(GameTestHelper h) {
        Player player = h.makeMockPlayer(GameType.CREATIVE);
        RegenPsiEvent event = fireRegen(player);
        h.assertTrue(event.getPlayerRegen() > 0, "creative players regenerate without cells");
        h.succeed();
    }

    @GameTest(template = EMPTY, timeoutTicks = 100)
    public static void fluxResonatorChargesCell(GameTestHelper h) {
        if (!PsioBlocks.FLUX_RESONATOR.isBound()) {
            h.succeed(); // content disabled in psio-startup.toml
            return;
        }
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, PsioBlocks.FLUX_RESONATOR.get());
        FluxResonatorBlockEntity be = h.getBlockEntity(pos);
        BlockPos abs = h.absolutePos(pos);

        IEnergyStorage energy = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, abs, null);
        h.assertTrue(energy != null, "energy capability");
        h.assertValueEqual(energy.receiveEnergy(32 * 1000, false), 32 * 1000, "FE accepted");

        be.getInputSlot().insertItem(0, new ItemStack(PsioItems.PSI_CELLS.get(CellTier.TIER_1).get()), false);
        h.assertTrue(be.getInputSlot().insertItem(0, new ItemStack(Items.DIRT), true).getCount() == 1,
                "slot must reject non-cells");

        h.succeedWhen(() -> {
            int charge = cell(h, be.getInputSlot().getStackInSlot(0)).getStoredCharge();
            h.assertValueEqual(charge, 1000, "cell charge (32 FE = 1 Psi)");
            h.assertValueEqual(energy.getEnergyStored(), 0, "FE consumed");
        });
    }

    @GameTest(template = EMPTY)
    public static void psiProviderExtract(GameTestHelper h) {
        if (!PsioBlocks.FLUX_RESONATOR.isBound()) {
            h.succeed(); // content disabled in psio-startup.toml
            return;
        }
        BlockPos pos = new BlockPos(1, 1, 1);
        h.setBlock(pos, PsioBlocks.FLUX_RESONATOR.get());
        BlockPos abs = h.absolutePos(pos);
        IEnergyStorage energy = h.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, abs, null);
        energy.receiveEnergy(32 * 500, false);
        h.succeedWhen(() -> {
            PsiProvider provider = h.getLevel().getCapability(PsioCapabilities.PSI_PROVIDER, abs, null);
            h.assertTrue(provider != null, "psi provider capability");
            h.assertValueEqual(provider.getPsiEnergy(), 500, "buffered Psi");
            h.assertValueEqual(provider.extractPsiEnergy(200, false), 200, "extracted");
            h.assertValueEqual(provider.getPsiEnergy(), 300, "left");
        });
    }

    static boolean silverPresent() {
        return BuiltInRegistries.ITEM.getTag(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/silver")))
                .map(tag -> tag.size() > 0).orElse(false);
    }

    @GameTest(template = EMPTY)
    public static void recipesLoaded(GameTestHelper h) {
        RecipeManager rm = h.getLevel().getServer().getRecipeManager();
        // no silver in this test environment, so the iron fallbacks must be active
        // silver recipes when some mod provides silver ingots, iron otherwise
        String active = silverPresent() ? "" : "_iron";
        String inactive = silverPresent() ? "_iron" : "";
        boolean flux = PsioBlocks.FLUX_RESONATOR.isBound();
        boolean mekanism = ModList.get().isLoaded("mekanism");
        String fluxRecipe = mekanism ? "flux_resonator_mekanism" : "flux_resonator" + active;
        String fluxOther = mekanism ? "flux_resonator" + active : "flux_resonator_mekanism";
        h.assertValueEqual(rm.byKey(Psio.id(fluxRecipe)).isPresent(), flux, "recipe psio:" + fluxRecipe + " follows its toggle");
        for (String id : List.of("psi_cell_t1" + active, "psi_glass" + active, "psi_hypostim" + active,
                "psi_cell_t2", "psi_cell_t3", "psi_cell_t4")) {
            h.assertTrue(rm.byKey(Psio.id(id)).isPresent(), "missing recipe psio:" + id);
        }
        for (String id : List.of("psi_cell_t1" + inactive, "psi_glass" + inactive, fluxOther)) {
            h.assertFalse(rm.byKey(Psio.id(id)).isPresent(), "recipe psio:" + id + " should be disabled");
        }
        h.succeed();
    }

    /** Every ingredient of every loaded Psio recipe must match at least one item, or the recipe can't be made. */
    @GameTest(template = EMPTY)
    public static void recipeIngredientsResolvable(GameTestHelper h) {
        List<String> broken = new java.util.ArrayList<>();
        for (RecipeHolder<?> holder : h.getLevel().getServer().getRecipeManager().getRecipes()) {
            if (!holder.id().getNamespace().equals(Psio.MOD_ID)) {
                continue;
            }
            var ingredients = holder.value().getIngredients();
            for (int i = 0; i < ingredients.size(); i++) {
                var ingredient = ingredients.get(i);
                if (!ingredient.isEmpty() && ingredient.getItems().length == 0) {
                    broken.add(holder.id() + " #" + i);
                }
            }
        }
        h.assertTrue(broken.isEmpty(), "ingredients that match no item: " + broken);
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void cellUpgradeKeepsCharge(GameTestHelper h) {
        RecipeHolder<?> holder = h.getLevel().getServer().getRecipeManager().byKey(Psio.id("psi_cell_t2")).orElseThrow();
        var psigem = BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(PsiAPI.MOD_ID, "psigem"));
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        List<ItemStack> grid = List.of(
                gold, new ItemStack(Items.EMERALD), gold.copy(),
                new ItemStack(psigem), charged(CellTier.TIER_1, 1234), new ItemStack(psigem),
                gold.copy(), new ItemStack(Items.REDSTONE), gold.copy());
        CraftingInput input = CraftingInput.of(3, 3, grid);
        @SuppressWarnings("unchecked")
        var recipe = (net.minecraft.world.item.crafting.Recipe<CraftingInput>) holder.value();
        h.assertTrue(recipe.matches(input, h.getLevel()), "upgrade recipe should match");
        ItemStack out = recipe.assemble(input, h.getLevel().registryAccess());
        h.assertTrue(out.is(PsioItems.PSI_CELLS.get(CellTier.TIER_2).get()), "output is tier 2");
        h.assertValueEqual(cell(h, out).getStoredCharge(), 1234, "charge carried over");
        h.succeed();
    }

    /** Psi 1.21.1-110 locks pieces behind group advancements; Psio's piece belongs to no group and must stay usable. */
    @GameTest(template = EMPTY)
    public static void spellPieceAvailableToSurvivalPlayers(GameTestHelper h) {
        if (!PsioStartupConfig.ENABLE_DRAW_ENERGY.get()) {
            h.succeed(); // content disabled in psio-startup.toml
            return;
        }
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        var registries = h.getLevel().registryAccess();
        ResourceLocation piece = Psio.id("trick_draw_energy");
        h.assertTrue(PsiAPI.isPieceEnabled(registries, piece), "piece enabled");
        h.assertFalse(PsiAPI.isPieceLocked(player, registries, piece), "piece must not be locked");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void spellPieceRegistered(GameTestHelper h) {
        if (!PsioStartupConfig.ENABLE_DRAW_ENERGY.get()) {
            h.succeed(); // content disabled in psio-startup.toml
            return;
        }
        h.assertTrue(PsiAPI.SPELL_PIECE_REGISTRY.containsKey(Psio.id("trick_draw_energy")), "draw energy piece");
        h.succeed();
    }

    /** A server player that is not added to the player list (so no mod tries to network with it). */
    private static ServerPlayer detachedPlayer(GameTestHelper h) {
        ServerPlayer player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(),
                new GameProfile(UUID.randomUUID(), "psio-test"), ClientInformation.createDefault());
        player.setPos(h.absoluteVec(new Vec3(1.5D, 1D, 1.5D)));
        return player;
    }

    @GameTest(template = EMPTY)
    public static void xpOrbConvertsToPsi(GameTestHelper h) {
        ServerPlayer player = detachedPlayer(h);
        PlayerData data = PlayerDataHandler.get(player);
        data.availablePsi = 0;
        int xpBefore = player.totalExperience;

        ExperienceOrb orb = new ExperienceOrb(h.getLevel(), player.getX(), player.getY(), player.getZ(), 10);
        player.takeXpDelay = 0;
        orb.playerTouch(player);

        // 10 XP * 0.75 * 150 = 1125 Psi, costing floor(1125 / 150) = 7 XP
        h.assertValueEqual(data.availablePsi, 1125, "Psi gained from orb");
        h.assertValueEqual(player.totalExperience - xpBefore, 3, "XP kept from orb");
        h.succeed();
    }

    @GameTest(template = EMPTY)
    public static void commandXpIsNotConverted(GameTestHelper h) {
        ServerPlayer player = detachedPlayer(h);
        PlayerData data = PlayerDataHandler.get(player);
        data.availablePsi = 0;
        int xpBefore = player.totalExperience;
        player.giveExperiencePoints(10);
        h.assertValueEqual(data.availablePsi, 0, "no Psi from non-orb XP");
        h.assertValueEqual(player.totalExperience - xpBefore, 10, "all XP kept");
        h.succeed();
    }

    private PsioGameTests() {
    }
}
