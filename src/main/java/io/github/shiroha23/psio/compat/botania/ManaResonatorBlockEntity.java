package io.github.shiroha23.psio.compat.botania;

import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import velrondevs.botania.api.mana.ManaReceiver;

/**
 * Psionic Lensing Pedestal: turns Botania mana into Psi. Mana arrives as bursts from a Mana Spreader aimed at it.
 * The cell sits on top of the pedestal.
 */
public class ManaResonatorBlockEntity extends PsiChargerBlockEntity implements ManaReceiver {

    private static final String TAG_MANA = "Mana";

    private int mana;

    public ManaResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(BotaniaCompat.GENERATOR.blockEntity.get(), pos, state, PsioConfig.MANA);
    }

    @Override
    public int getSourceAmount() {
        return mana;
    }

    @Override
    public int getSourceCapacity() {
        return conversion.sourceBuffer();
    }

    @Override
    protected void generate() {
        int used = convert(mana);
        if (used > 0) {
            mana -= used;
            setChanged();
        }
    }

    @Override
    protected boolean syncsToClient() {
        return true;
    }

    // ---- ManaReceiver ----

    @Override
    public Level getManaReceiverLevel() {
        return level;
    }

    @Override
    public BlockPos getManaReceiverPos() {
        return worldPosition;
    }

    @Override
    public int getCurrentMana() {
        return mana;
    }

    @Override
    public boolean isFull() {
        return mana >= getSourceCapacity();
    }

    @Override
    public void receiveMana(int amount) {
        int next = Mth.clamp(mana + amount, 0, getSourceCapacity());
        if (next != mana) {
            mana = next;
            setChanged();
        }
    }

    @Override
    public boolean canReceiveManaFromBursts() {
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_MANA, mana);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        mana = Math.max(0, tag.getInt(TAG_MANA));
    }
}
