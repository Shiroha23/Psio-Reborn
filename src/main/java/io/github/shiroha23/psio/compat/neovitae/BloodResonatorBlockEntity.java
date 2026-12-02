package io.github.shiroha23.psio.compat.neovitae;

import com.breakinblocks.neovitae.api.NeoVitaeAPI;
import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.api.soul.IAnima;
import com.breakinblocks.neovitae.common.datacomponent.Binding;
import com.breakinblocks.neovitae.common.fluid.NVFluids;
import com.breakinblocks.neovitae.common.item.BloodOrbItem;
import com.breakinblocks.neovitae.common.item.IBindable;
import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.blockentity.FluidChargerBlockEntity;
import io.github.shiroha23.psio.menu.ChargerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;

/**
 * Sanguine Psiogenesis Device: turns Essentia Vitae (Neo Vitae's life essence) into Psi. It takes the fluid from
 * pipes or buckets, and a bound blood orb in its orb slot syphons EV straight from the owner's soul network.
 */
public class BloodResonatorBlockEntity extends FluidChargerBlockEntity implements MenuProvider {

    public static final TagKey<Fluid> LIFE_ESSENCE = TagKey.create(Registries.FLUID, Psio.id("life_essence"));
    private static final String TAG_ORB = "Orb";
    private static final int SYPHON_INTERVAL = 10;

    private final ItemStackHandler orbSlot = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.getItem() instanceof BloodOrbItem;
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        protected void onContentsChanged(int slot) {
            setChanged();
        }
    };

    public BloodResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(NeoVitaeCompat.GENERATOR.blockEntity.get(), pos, state, PsioConfig.LIFE_ESSENCE, LIFE_ESSENCE);
    }

    public ItemStackHandler getOrbSlot() {
        return orbSlot;
    }

    @Override
    protected void generate() {
        if (level != null && level.getGameTime() % SYPHON_INTERVAL == 0) {
            syphonFromOrb();
        }
        super.generate();
    }

    private void syphonFromOrb() {
        int missing = tank.getCapacity() - tank.getFluidAmount();
        ItemStack orb = orbSlot.getStackInSlot(0);
        if (missing <= 0 || !(orb.getItem() instanceof IBindable bindable)) {
            return;
        }
        Binding binding = bindable.getBinding(orb);
        if (binding == null || binding.isEmpty()) {
            return;
        }
        IAnima anima = NeoVitaeAPI.getInstance().getAnima(binding.uuid());
        int request = Math.min(missing, anima.getCurrentEV());
        if (request <= 0) {
            return;
        }
        int syphoned = anima.syphon(AnimaTicket.create(request));
        if (syphoned > 0) {
            tank.fill(new FluidStack(NVFluids.ESSENTIA_VITAE_SOURCE.get(), syphoned), IFluidHandler.FluidAction.EXECUTE);
        }
    }

    @Override
    public List<ItemStack> getDrops() {
        return List.of(getInputSlot().getStackInSlot(0), orbSlot.getStackInSlot(0));
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.psio.blood_resonator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ChargerMenu(Objects.requireNonNull(NeoVitaeCompat.menu).get(), containerId, inventory, this, orbSlot);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(TAG_ORB, orbSlot.serializeNBT(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_ORB)) {
            orbSlot.deserializeNBT(registries, tag.getCompound(TAG_ORB));
        }
    }
}
