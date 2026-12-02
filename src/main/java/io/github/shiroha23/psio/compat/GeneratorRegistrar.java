package io.github.shiroha23.psio.compat;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.block.PsiChargerBlock;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.menu.ChargerMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Registers one optional Psi generator (block, item, block entity and optionally a menu) for a mod integration.
 * Every integration gets its own registers, so a disabled or absent integration registers nothing at all.
 */
public final class GeneratorRegistrar<BE extends PsiChargerBlockEntity> {

    /** Every generator item added by an integration, for the creative tab. */
    public static final List<DeferredItem<BlockItem>> TAB_ITEMS = new ArrayList<>();

    public final DeferredBlock<PsiChargerBlock> block;
    public final DeferredItem<BlockItem> item;
    public final DeferredHolder<BlockEntityType<?>, BlockEntityType<BE>> blockEntity;

    private final DeferredRegister<MenuType<?>> menus;
    private DeferredHolder<MenuType<?>, MenuType<ChargerMenu>> menu;

    @SuppressWarnings("DataFlowIssue")
    public GeneratorRegistrar(IEventBus bus, String name, MapColor color, SoundType sound,
                              BlockEntityType.BlockEntitySupplier<BE> factory, PsiChargerBlock.Interaction interaction,
                              String tooltipKey, VoxelShape shape) {
        DeferredRegister.Blocks blocks = DeferredRegister.createBlocks(Psio.MOD_ID);
        DeferredRegister.Items items = DeferredRegister.createItems(Psio.MOD_ID);
        DeferredRegister<BlockEntityType<?>> blockEntities = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Psio.MOD_ID);
        menus = DeferredRegister.create(Registries.MENU, Psio.MOD_ID);

        Holder<BE> typeRef = new Holder<>();
        block = blocks.register(name, () -> new PsiChargerBlock(BlockBehaviour.Properties.of()
                .mapColor(color).strength(4F, 6F).sound(sound).requiresCorrectToolForDrops().noOcclusion(),
                typeRef, interaction, tooltipKey, shape));
        item = items.registerSimpleBlockItem(block, new Item.Properties());
        blockEntity = blockEntities.register(name, () -> BlockEntityType.Builder.of(factory, block.get()).build(null));
        typeRef.holder = blockEntity;

        blocks.register(bus);
        items.register(bus);
        blockEntities.register(bus);
        menus.register(bus);
        TAB_ITEMS.add(item);
    }

    /** Adds a GUI for this generator. */
    public DeferredHolder<MenuType<?>, MenuType<ChargerMenu>> withMenu(String name, boolean extraSlot) {
        menu = menus.register(name, () -> ChargerMenu.createType(() -> menu.get(), extraSlot));
        return menu;
    }

    /** Late-bound reference to the block entity type (the block needs it before it is registered). */
    private static final class Holder<BE extends PsiChargerBlockEntity> implements Supplier<BlockEntityType<BE>> {
        DeferredHolder<BlockEntityType<?>, BlockEntityType<BE>> holder;

        @Override
        public BlockEntityType<BE> get() {
            return holder.get();
        }
    }
}
