package io.github.shiroha23.psio.blockentity;

import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.menu.ChargerMenu;
import io.github.shiroha23.psio.registry.PsioRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.energy.IEnergyStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Converts Forge Energy into Psi.
 */
public class FluxResonatorBlockEntity extends PsiChargerBlockEntity implements MenuProvider {

    private static final String TAG_ENERGY = "Energy";

    private int energy;

    private final IEnergyStorage energyStorage = new IEnergyStorage() {
        @Override
        public int receiveEnergy(int toReceive, boolean simulate) {
            int moved = Mth.clamp(Math.min(toReceive, conversion.sourceRate()), 0, getMaxEnergyStored() - energy);
            if (!simulate && moved > 0) {
                energy += moved;
                setChanged();
            }
            return moved;
        }

        @Override
        public int extractEnergy(int toExtract, boolean simulate) {
            return 0;
        }

        @Override
        public int getEnergyStored() {
            return energy;
        }

        @Override
        public int getMaxEnergyStored() {
            return conversion.sourceBuffer();
        }

        @Override
        public boolean canExtract() {
            return false;
        }

        @Override
        public boolean canReceive() {
            return true;
        }
    };

    public FluxResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(PsioRegistries.FLUX_RESONATOR_BE.get(), pos, state, PsioConfig.FORGE_ENERGY);
    }

    public IEnergyStorage getEnergyStorage() {
        return energyStorage;
    }

    @Override
    public int getSourceAmount() {
        return energy;
    }

    @Override
    public int getSourceCapacity() {
        return energyStorage.getMaxEnergyStored();
    }

    @Override
    protected void generate() {
        int used = convert(energy);
        if (used > 0) {
            energy -= used;
        }
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.psio.flux_resonator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ChargerMenu(PsioRegistries.FLUX_RESONATOR_MENU.get(), containerId, inventory, this, null);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_ENERGY, energy);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        energy = Math.max(0, tag.getInt(TAG_ENERGY));
    }
}
