package io.github.shiroha23.psio.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.TTAspects;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaAccess;
import com.leclowndu93150.thaumaturge.api.essentia.EssentiaPull;
import com.leclowndu93150.thaumaturge.api.essentia.IEssentiaConduit;
import com.leclowndu93150.thaumaturge.content.essentia.EssentiaTransportHelper;
import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.menu.ChargerMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Potentia Inverter: turns potentia essentia into Psi. It draws potentia from adjacent essentia tubes and jars
 * with a suction of 128, and also accepts potentia pushed into it.
 */
public class EssentiaResonatorBlockEntity extends PsiChargerBlockEntity implements IEssentiaConduit, MenuProvider {

    private static final String TAG_ESSENTIA = "Essentia";
    private static final int SUCTION = 128;
    private static final int PULL_INTERVAL = 5;

    private int essentia;
    @Nullable
    private Holder<IAspect> potentia;

    public EssentiaResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(ThaumaturgeCompat.GENERATOR.blockEntity.get(), pos, state, PsioConfig.ESSENTIA);
    }

    @Nullable
    private Holder<IAspect> potentia() {
        if (potentia == null && level != null) {
            potentia = EssentiaTransportHelper.resolve(level, TTAspects.POTENTIA);
        }
        return potentia;
    }

    private int space() {
        return Math.max(0, getSourceCapacity() - essentia);
    }

    @Override
    public int getSourceAmount() {
        return essentia;
    }

    @Override
    public int getSourceCapacity() {
        return conversion.sourceBuffer();
    }

    @Override
    protected void generate() {
        if (level != null && level.getGameTime() % PULL_INTERVAL == 0) {
            pullFromNeighbours();
        }
        int used = convert(essentia);
        if (used > 0) {
            essentia -= used;
            setChanged();
        }
    }

    private void pullFromNeighbours() {
        Holder<IAspect> aspect = potentia();
        if (aspect == null || level == null) {
            return;
        }
        for (Direction dir : Direction.values()) {
            int space = space();
            if (space <= 0) {
                return;
            }
            Direction back = dir.getOpposite();
            IEssentiaConduit source = EssentiaAccess.conduit(level, worldPosition.relative(dir), back);
            if (source == null || !source.releasesOn(back) || source.heldAmount(back) <= 0
                    || !aspect.equals(source.heldAspect(back))
                    || source.pull(back).strength() >= SUCTION || SUCTION < source.pullThreshold()) {
                continue;
            }
            int taken = source.extract(aspect, Math.min(space, source.heldAmount(back)), back, false);
            if (taken > 0) {
                essentia += taken;
                setChanged();
            }
        }
    }

    // ---- IEssentiaConduit ----

    @Override
    public int insert(Holder<IAspect> aspect, int amount, Direction side, boolean simulate) {
        if (!aspect.equals(potentia())) {
            return 0;
        }
        int accepted = Math.min(Math.max(amount, 0), space());
        if (!simulate && accepted > 0) {
            essentia += accepted;
            setChanged();
        }
        return accepted;
    }

    @Override
    public int extract(Holder<IAspect> aspect, int amount, Direction side, boolean simulate) {
        return 0;
    }

    @Nullable
    @Override
    public Holder<IAspect> heldAspect(Direction side) {
        return essentia > 0 ? potentia() : null;
    }

    @Override
    public int heldAmount(Direction side) {
        return essentia;
    }

    @Override
    public EssentiaPull pull(Direction side) {
        Holder<IAspect> aspect = potentia();
        return aspect == null || space() <= 0 ? EssentiaPull.NONE : EssentiaPull.of(aspect, SUCTION);
    }

    @Override
    public int pullThreshold() {
        return Integer.MAX_VALUE; // nothing may pull essentia out of the inverter
    }

    @Override
    public boolean releasesOn(Direction side) {
        return false;
    }

    @Override
    public boolean receivesOn(Direction side) {
        return true;
    }

    @Override
    public boolean connectsOn(Direction side) {
        return true;
    }

    // ---- GUI ----

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.psio.essentia_resonator");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ChargerMenu(Objects.requireNonNull(ThaumaturgeCompat.menu).get(), containerId, inventory, this, null);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt(TAG_ESSENTIA, essentia);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        essentia = Math.max(0, tag.getInt(TAG_ESSENTIA));
    }
}
