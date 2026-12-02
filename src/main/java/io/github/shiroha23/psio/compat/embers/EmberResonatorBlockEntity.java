package io.github.shiroha23.psio.compat.embers;

import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import com.rekindled.embers.api.power.IEmberCapability;
import com.rekindled.embers.api.power.IEmberPacketReceiver;
import com.rekindled.embers.entity.EmberPacketEntity;
import com.rekindled.embers.power.DefaultEmberCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import io.github.shiroha23.psio.client.PsiFx;

/**
 * Psionic Induction Cage: turns ember into Psi. Ember arrives as packets from an Ember Emitter (or anything else
 * that pushes into the ember capability). The cell sits inside the cage.
 */
public class EmberResonatorBlockEntity extends PsiChargerBlockEntity implements IEmberPacketReceiver {

    private static final String TAG_EMBER = "Ember";

    private final DefaultEmberCapability ember = new DefaultEmberCapability() {
        @Override
        public void onContentsChanged() {
            super.onContentsChanged();
            setChanged();
        }
    };

    public EmberResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(EmbersCompat.GENERATOR.blockEntity.get(), pos, state, PsioConfig.EMBER);
        ember.setEmberCapacity(conversion.sourceBuffer());
    }

    public IEmberCapability getEmber() {
        return ember;
    }

    @Override
    public int getSourceAmount() {
        return (int) ember.getEmber();
    }

    @Override
    public int getSourceCapacity() {
        return (int) ember.getEmberCapacity();
    }

    @Override
    protected void generate() {
        int used = convert((int) Math.floor(ember.getEmber()));
        if (used > 0) {
            ember.removeAmount(used, true);
        }
    }

    // ---- IEmberPacketReceiver: the packet entity adds the ember through the capability itself ----

    @Override
    public boolean hasRoomFor(double amount) {
        return ember.getEmber() < ember.getEmberCapacity();
    }

    @Override
    public boolean onReceive(EmberPacketEntity packet) {
        return true;
    }

    @Override
    protected boolean syncsToClient() {
        return true;
    }

    @Override
    public void clientTick() {
        if (level == null) {
            return;
        }
        RandomSource rand = level.random;
        double x = worldPosition.getX() + 0.5D;
        double y = worldPosition.getY() + 0.25D;
        double z = worldPosition.getZ() + 0.5D;
        float fracPsi = psi / (float) Math.max(1, getPsiCapacity());
        if (fracPsi > 0F && rand.nextInt(3) == 0) {
            glow(rand, x, y, z, 0.3F, 0.4F, 0.9F, 1.75F + fracPsi * 1.75F);
        }
        ItemStack stack = getInputSlot().getStackInSlot(0);
        PsiCell cell = stack.getCapability(PsioCapabilities.PSI_CELL);
        if (cell != null && cell.getStoredCharge() < cell.getMaxCharge() && psi > 0) {
            glow(rand, x, y, z, 0.3F, 0.4F, 0.9F, 3F);
        }
    }

    private void glow(RandomSource rand, double x, double y, double z, float r, float g, float b, float size) {
        PsiFx.sparkle(level, x + rand.nextGaussian() * 0.075D, y, z + rand.nextGaussian() * 0.075D, r, g, b,
                (float) rand.nextGaussian() * 0.0085F, 0.03F, (float) rand.nextGaussian() * 0.0085F, size, 24);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        CompoundTag emberTag = new CompoundTag();
        ember.writeToNBT(emberTag);
        tag.put(TAG_EMBER, emberTag);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains(TAG_EMBER)) {
            double capacity = ember.getEmberCapacity();
            ember.deserializeNBT(tag.getCompound(TAG_EMBER));
            ember.setEmberCapacity(capacity); // capacity comes from config, not from the save
        }
    }
}
