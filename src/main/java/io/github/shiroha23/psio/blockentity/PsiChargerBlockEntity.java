package io.github.shiroha23.psio.blockentity;

import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsiProvider;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.menu.ChargerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Base for every machine that turns some resource into Psi. It owns a Psi buffer, a single cell slot that
 * gets charged from the buffer, and exposes the buffer to "Trick: Draw Energy".
 * <p>
 * Subclasses provide the source resource ({@link #getSourceAmount()} / {@link #getSourceCapacity()}) and turn it
 * into Psi in {@link #generate()} with {@link #convert(int)}.
 */
public abstract class PsiChargerBlockEntity extends BlockEntity {

    private static final String TAG_PSI = "Psi";
    private static final String TAG_INPUT = "Input";
    /** Client sync of the Psi buffer is throttled to this many ticks (the cell slot syncs immediately). */
    private static final int SYNC_INTERVAL = 10;

    protected final PsioConfig.Conversion conversion;
    protected int psi;
    private boolean syncPending;
    private int syncCooldown;

    private final ItemStackHandler inputSlot = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            PsiCell cell = stack.getCapability(PsioCapabilities.PSI_CELL);
            return cell != null && cell.canReceiveCharge();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
            if (syncsToClient()) {
                syncNow();
            }
        }
    };

    /**
     * What pipes and hoppers see: they may insert cells, but only take out cells that are full (or cannot be
     * charged at all), so automation does not pull a cell off the charger halfway.
     */
    private final IItemHandler automationSlot = new IItemHandler() {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return inputSlot.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return inputSlot.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            PsiCell cell = inputSlot.getStackInSlot(slot).getCapability(PsioCapabilities.PSI_CELL);
            if (cell != null && cell.canReceiveCharge() && cell.getStoredCharge() < cell.getMaxCharge()) {
                return ItemStack.EMPTY;
            }
            return inputSlot.extractItem(slot, amount, simulate);
        }

        @Override
        public int getSlotLimit(int slot) {
            return inputSlot.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return inputSlot.isItemValid(slot, stack);
        }
    };

    private final PsiProvider psiProvider = new PsiProvider() {
        @Override
        public int getPsiEnergy() {
            return psi;
        }

        @Override
        public int getPsiEnergyMax() {
            return getPsiCapacity();
        }

        @Override
        public int extractPsiEnergy(int amount, boolean simulate) {
            int moved = Mth.clamp(amount, 0, psi);
            if (!simulate && moved > 0) {
                psi -= moved;
                markDirty();
            }
            return moved;
        }

        @Override
        public int receivePsiEnergy(int amount, boolean simulate) {
            int moved = Mth.clamp(amount, 0, getPsiCapacity() - psi);
            if (!simulate && moved > 0) {
                psi += moved;
                markDirty();
            }
            return moved;
        }
    };

    /** 8 shorts: psi, psiMax, source, sourceMax, each split into low/high 16 bits. */
    private final ContainerData containerData = new ContainerData() {
        @Override
        public int get(int index) {
            int value = switch (index / 2) {
                case 0 -> psi;
                case 1 -> getPsiCapacity();
                case 2 -> getSourceAmount();
                default -> getSourceCapacity();
            };
            return (index % 2 == 0) ? (value & 0xFFFF) : (value >>> 16);
        }

        @Override
        public void set(int index, int value) {
            // read-only on the server
        }

        @Override
        public int getCount() {
            return ChargerMenu.DATA_COUNT;
        }
    };

    protected PsiChargerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, PsioConfig.Conversion conversion) {
        super(type, pos, state);
        this.conversion = conversion;
    }

    public ItemStackHandler getInputSlot() {
        return inputSlot;
    }

    /** The item handler exposed to pipes and hoppers. */
    public IItemHandler getAutomationSlot() {
        return automationSlot;
    }

    /**
     * Whether clients need this block entity's state (cell, Psi) for rendering. Only chargers that draw their
     * cell in the world do; GUI chargers get their numbers through the menu instead.
     */
    protected boolean syncsToClient() {
        return false;
    }

    public PsiProvider getPsiProvider() {
        return psiProvider;
    }

    public ContainerData getContainerData() {
        return containerData;
    }

    public int getPsi() {
        return psi;
    }

    public int getPsiCapacity() {
        return PsioConfig.get(conversion.psiBuffer);
    }

    /** Items dropped when the block is broken. */
    public List<ItemStack> getDrops() {
        return List.of(inputSlot.getStackInSlot(0));
    }

    /** Amount of the source resource currently buffered (FE, mB, ember...). */
    public abstract int getSourceAmount();

    public abstract int getSourceCapacity();

    /** Called every server tick. */
    public void serverTick() {
        generate();
        chargeCell();
        if (syncPending && --syncCooldown <= 0) {
            syncNow();
        }
    }

    /** Called every client tick, for particles. */
    public void clientTick() {
    }

    /** Produce Psi from the machine's source resource. */
    protected abstract void generate();

    /**
     * Converts up to {@code sourceAvailable} units of the source resource into Psi, respecting buffer space and
     * the configured rate.
     *
     * @return how many source units were consumed
     */
    protected int convert(int sourceAvailable) {
        int space = getPsiCapacity() - psi;
        if (space <= 0 || sourceAvailable <= 0) {
            return 0;
        }
        double ratio = PsioConfig.get(conversion.ratio);
        int sourceUsed = Math.min(sourceAvailable, conversion.sourceRate());
        int psiGained = (int) Math.min(space, Math.floor(sourceUsed * ratio));
        if (psiGained <= 0) {
            return 0;
        }
        int consumed = (int) Math.min(sourceUsed, Math.ceil(psiGained / ratio));
        psi += psiGained;
        markDirty();
        return consumed;
    }

    private void chargeCell() {
        if (psi <= 0) {
            return;
        }
        ItemStack stack = inputSlot.getStackInSlot(0);
        if (stack.isEmpty()) {
            return;
        }
        PsiCell cell = stack.getCapability(PsioCapabilities.PSI_CELL);
        if (cell != null && cell.canReceiveCharge()) {
            int moved = cell.injectCharge(psi, false);
            if (moved > 0) {
                psi -= moved;
                markDirty(); // throttled client sync: the cell's charge drives the spell-circle animation
            }
        }
    }

    /** Marks the block entity for saving and schedules a (throttled) client sync. */
    protected void markDirty() {
        setChanged();
        if (syncsToClient() && !syncPending) {
            syncPending = true;
            syncCooldown = SYNC_INTERVAL;
        }
    }

    protected void syncNow() {
        syncPending = false;
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_PSI, psi);
        tag.put(TAG_INPUT, inputSlot.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        psi = Math.max(0, tag.getInt(TAG_PSI));
        if (tag.contains(TAG_INPUT)) {
            inputSlot.deserializeNBT(registries, tag.getCompound(TAG_INPUT));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Nullable
    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
