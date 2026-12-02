package io.github.shiroha23.psio.block;

import com.mojang.serialization.MapCodec;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.util.PsioText;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.function.Supplier;

/**
 * Block for every Psi charger.
 * <ul>
 *     <li>{@link Interaction#MENU}: right-click opens a GUI (the block entity must be a {@link MenuProvider}).</li>
 *     <li>{@link Interaction#IN_WORLD}: right-click with a cell places it on the machine, empty-handed takes it back.</li>
 * </ul>
 * Both kinds accept fluid containers (buckets etc.) if the block entity exposes a fluid handler.
 */
public class PsiChargerBlock extends BaseEntityBlock {

    public enum Interaction { MENU, IN_WORLD }

    private final MapCodec<PsiChargerBlock> codec = MapCodec.unit(this);
    private final Supplier<? extends BlockEntityType<? extends PsiChargerBlockEntity>> type;
    private final Interaction interaction;
    private final String tooltipKey;
    private final VoxelShape shape;

    public PsiChargerBlock(Properties properties, Supplier<? extends BlockEntityType<? extends PsiChargerBlockEntity>> type,
                           Interaction interaction, String tooltipKey, VoxelShape shape) {
        super(properties);
        this.type = type;
        this.interaction = interaction;
        this.tooltipKey = tooltipKey;
        this.shape = shape;
    }

    public PsiChargerBlock(Properties properties, Supplier<? extends BlockEntityType<? extends PsiChargerBlockEntity>> type,
                           Interaction interaction, String tooltipKey) {
        this(properties, type, interaction, tooltipKey, Shapes.block());
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return codec;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return type.get().create(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> blockEntityType) {
        if (blockEntityType != type.get()) {
            return null;
        }
        return level.isClientSide
                ? (l, p, s, be) -> ((PsiChargerBlockEntity) be).clientTick()
                : (l, p, s, be) -> ((PsiChargerBlockEntity) be).serverTick();
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        // fill the machine's tank from buckets and other fluid containers
        if (level.getCapability(Capabilities.FluidHandler.BLOCK, pos, hit.getDirection()) != null
                && FluidUtil.getFluidHandler(stack).isPresent()
                && FluidUtil.interactWithFluidHandler(player, hand, level, pos, hit.getDirection())) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (interaction == Interaction.IN_WORLD && level.getBlockEntity(pos) instanceof PsiChargerBlockEntity be) {
            PsiCell cell = stack.getCapability(PsioCapabilities.PSI_CELL);
            if (cell != null && cell.canReceiveCharge() && be.getInputSlot().getStackInSlot(0).isEmpty()) {
                if (!level.isClientSide) {
                    ItemStack rest = be.getInputSlot().insertItem(0, stack.copyWithCount(1), false);
                    if (rest.isEmpty()) {
                        stack.consume(1, player);
                    }
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof PsiChargerBlockEntity be)) {
            return InteractionResult.PASS;
        }
        if (interaction == Interaction.MENU) {
            if (!level.isClientSide && player instanceof ServerPlayer sp && be instanceof MenuProvider provider) {
                sp.openMenu(provider, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        ItemStack held = be.getInputSlot().getStackInSlot(0);
        if (held.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            ItemStack taken = be.getInputSlot().extractItem(0, held.getCount(), false);
            ItemHandlerHelper.giveItemToPlayer(player, taken);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof PsiChargerBlockEntity be) {
            for (ItemStack stack : be.getDrops()) {
                if (!stack.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack);
                }
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(PsioText.info(tooltipKey));
    }

    /** Shape helper in pixels, like {@link Block#box}. */
    public static VoxelShape box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return Block.box(x1, y1, z1, x2, y2, z2);
    }
}
