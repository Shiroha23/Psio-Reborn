package io.github.shiroha23.psio.blockentity;

import io.github.shiroha23.psio.PsioConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * A charger whose source resource is a fluid (matched by a fluid tag, so the fluid's mod need not be on the
 * classpath). The tank only accepts fluid from outside; it never gives any back.
 */
public abstract class FluidChargerBlockEntity extends PsiChargerBlockEntity {

    private static final String TAG_TANK = "Tank";

    protected final FluidTank tank;

    private final IFluidHandler inputOnly = new IFluidHandler() {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int index) {
            return tank.getFluid();
        }

        @Override
        public int getTankCapacity(int index) {
            return tank.getCapacity();
        }

        @Override
        public boolean isFluidValid(int index, FluidStack stack) {
            return tank.isFluidValid(stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return tank.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }
    };

    protected FluidChargerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state,
                                      PsioConfig.Conversion conversion, TagKey<Fluid> fluidTag) {
        super(type, pos, state, conversion);
        this.tank = new FluidTank(conversion.sourceBuffer(), stack -> stack.is(fluidTag)) {
            @Override
            protected void onContentsChanged() {
                setChanged();
            }
        };
    }

    /** The fluid handler exposed to pipes and buckets: fill only. */
    public IFluidHandler getFluidHandler() {
        return inputOnly;
    }

    public FluidTank getTank() {
        return tank;
    }

    @Override
    public int getSourceAmount() {
        return tank.getFluidAmount();
    }

    @Override
    public int getSourceCapacity() {
        return tank.getCapacity();
    }

    @Override
    protected void generate() {
        int used = convert(tank.getFluidAmount());
        if (used > 0) {
            tank.drain(used, IFluidHandler.FluidAction.EXECUTE);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_TANK, tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_TANK)) {
            tank.readFromNBT(registries, tag.getCompound(TAG_TANK));
        }
    }
}
