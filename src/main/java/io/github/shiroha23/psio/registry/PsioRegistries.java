package io.github.shiroha23.psio.registry;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.PsioStartupConfig;
import io.github.shiroha23.psio.blockentity.FluxResonatorBlockEntity;
import io.github.shiroha23.psio.compat.GeneratorRegistrar;
import io.github.shiroha23.psio.entity.PsiFlareEntity;
import io.github.shiroha23.psio.item.CellTier;
import io.github.shiroha23.psio.menu.ChargerMenu;
import io.github.shiroha23.psio.recipe.CellUpgradeRecipe;
import io.github.shiroha23.psio.spell.PieceTrickDrawEnergy;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import vazkii.psi.api.PsiAPI;
import vazkii.psi.api.spell.SpellPieceType;

/**
 * Everything that is not an item, block or data component.
 */
public final class PsioRegistries {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Psio.MOD_ID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Psio.MOD_ID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Psio.MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, Psio.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, Psio.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Psio.MOD_ID);
    public static final DeferredRegister<SpellPieceType> SPELL_PIECES =
            DeferredRegister.create(PsiAPI.SPELL_PIECE_REGISTRY_TYPE_KEY, Psio.MOD_ID);

    // ---- block entities ----
    @SuppressWarnings("DataFlowIssue")
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FluxResonatorBlockEntity>> FLUX_RESONATOR_BE =
            BLOCK_ENTITIES.register("flux_resonator", () -> BlockEntityType.Builder
                    .of(FluxResonatorBlockEntity::new, PsioBlocks.FLUX_RESONATOR.get()).build(null));

    // ---- menus ----
    public static final DeferredHolder<MenuType<?>, MenuType<ChargerMenu>> FLUX_RESONATOR_MENU =
            MENUS.register("flux_resonator", () -> ChargerMenu.createType(PsioRegistries::fluxMenu, false));

    private static MenuType<ChargerMenu> fluxMenu() {
        return FLUX_RESONATOR_MENU.get();
    }

    // ---- entities ----
    public static final DeferredHolder<EntityType<?>, EntityType<PsiFlareEntity>> PSI_FLARE =
            ENTITIES.register("psi_flare", () -> EntityType.Builder.<PsiFlareEntity>of(PsiFlareEntity::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build(Psio.id("psi_flare").toString()));

    // ---- sounds ----
    public static final DeferredHolder<SoundEvent, SoundEvent> DRAW_PSI =
            SOUNDS.register("draw_psi", () -> SoundEvent.createVariableRangeEvent(Psio.id("draw_psi")));

    // ---- recipes ----
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CellUpgradeRecipe>> CELL_UPGRADE =
            RECIPE_SERIALIZERS.register("cell_upgrade", CellUpgradeRecipe.Serializer::new);

    // ---- spell pieces ----
    public static final DeferredHolder<SpellPieceType, SpellPieceType> TRICK_DRAW_ENERGY =
            SPELL_PIECES.register(PieceTrickDrawEnergy.NAME, () -> SpellPieceType.ofClass(PieceTrickDrawEnergy.class));

    // ---- creative tab ----
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.psio"))
            .icon(() -> PsioItems.CREATIVE_CELL.get().getDefaultInstance())
            .displayItems((params, out) -> {
                // empty cells only: JEI treats a charged cell as the same item and would hide it as a duplicate
                for (CellTier tier : CellTier.values()) {
                    out.accept(PsioItems.PSI_CELLS.get(tier).get());
                }
                out.accept(PsioItems.PSI_HYPOSTIM.get());
                out.accept(PsioItems.CREATIVE_CELL.get());
                out.accept(PsioItems.PSI_GLASS.get());
                if (PsioItems.FLUX_RESONATOR.isBound()) {
                    out.accept(PsioItems.FLUX_RESONATOR.get());
                }
                GeneratorRegistrar.TAB_ITEMS.forEach(item -> out.accept(item.get()));
            })
            .build());

    public static void register(IEventBus bus) {
        PsioBlocks.BLOCKS.register(bus);
        PsioItems.ITEMS.register(bus);
        PsioDataComponents.COMPONENTS.register(bus);
        ENTITIES.register(bus);
        SOUNDS.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        TABS.register(bus);

        // Optional content: these registers only hold the toggled entries, so skipping them removes the content.
        if (PsioStartupConfig.ENABLE_FLUX_RESONATOR.get()) {
            PsioBlocks.FLUX_BLOCKS.register(bus);
            PsioItems.FLUX_ITEMS.register(bus);
            BLOCK_ENTITIES.register(bus);
            MENUS.register(bus);
        }
        if (PsioStartupConfig.ENABLE_DRAW_ENERGY.get()) {
            SPELL_PIECES.register(bus);
        }
    }

    private PsioRegistries() {
    }
}
