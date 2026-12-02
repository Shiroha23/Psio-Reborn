package io.github.shiroha23.psio.entity;

import io.github.shiroha23.psio.registry.PsioRegistries;
import io.github.shiroha23.psio.util.CellInventory;
import io.github.shiroha23.psio.util.PsiPlayerHelper;
import io.github.shiroha23.psio.api.PsiProvider;
import io.github.shiroha23.psio.api.PsioCapabilities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import io.github.shiroha23.psio.client.PsiFx;

/**
 * A ball of Psi energy that homes in on a player and gives them its energy on contact.
 * Purely visual on the client (sparkle particles); the server decides when it is absorbed.
 */
public class PsiFlareEntity extends Entity {

    private static final EntityDataAccessor<Integer> DATA_ENERGY =
            SynchedEntityData.defineId(PsiFlareEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_TARGET =
            SynchedEntityData.defineId(PsiFlareEntity.class, EntityDataSerializers.INT);

    private static final double CATCH_RADIUS_SQ = 2.5D * 2.5D;
    private static final double INITIAL_VELOCITY = 0.25D;
    private static final double GRAVITY_FACTOR = 4D;
    private static final int MAX_AGE = 100;

    /** Where the energy came from (server side only); anything the player can't take goes back there. */
    @Nullable
    private BlockPos source;

    public PsiFlareEntity(EntityType<? extends PsiFlareEntity> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public PsiFlareEntity(Level level, BlockPos source, Player target, int energy) {
        this(PsioRegistries.PSI_FLARE.get(), level);
        this.source = source;
        Vec3 pos = Vec3.atCenterOf(source);
        setPos(pos);
        entityData.set(DATA_ENERGY, energy);
        entityData.set(DATA_TARGET, target.getId());

        // launch in a random direction roughly perpendicular-ish to the target for a nice arc
        Vec3 dir = target.getEyePosition().subtract(pos).normalize();
        Vec3 axisA = findOrthogonal(dir).normalize();
        Vec3 axisB = axisA.cross(dir);
        double angle = random.nextDouble() * Math.PI * 2D;
        dir = dir.add(axisA.scale(Math.cos(angle))).add(axisB.scale(Math.sin(angle))).normalize();
        setDeltaMovement(dir.scale(INITIAL_VELOCITY));
    }

    private static Vec3 findOrthogonal(Vec3 v) {
        return Math.abs(v.x) > 0.1D ? new Vec3(v.y, -v.x, 0D) : new Vec3(0D, v.z, -v.y);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ENERGY, 0);
        builder.define(DATA_TARGET, -1);
    }

    public int getEnergy() {
        return entityData.get(DATA_ENERGY);
    }

    @Nullable
    private Player getTarget() {
        return level().getEntity(entityData.get(DATA_TARGET)) instanceof Player p ? p : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (tickCount > MAX_AGE) {
            if (!level().isClientSide()) {
                Player target = getTarget();
                if (target != null) {
                    impartTo(target);
                }
                discard();
            }
            return;
        }

        Player target = getTarget();
        if (target != null && target.isAlive()) {
            Vec3 delta = target.getEyePosition().subtract(position());
            double distSq = delta.lengthSqr();
            if (distSq <= CATCH_RADIUS_SQ) {
                if (!level().isClientSide()) {
                    impartTo(target);
                    discard();
                }
                return;
            }
            double dist = Math.sqrt(distSq);
            double clamped = Math.max(dist, 1D);
            double pull = GRAVITY_FACTOR / (dist * clamped * clamped);
            setDeltaMovement(getDeltaMovement().add(delta.scale(pull)));
        } else if (!level().isClientSide()) {
            refund(getEnergy()); // the caster is gone
            discard();
            return;
        }

        Vec3 motion = getDeltaMovement();
        setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);

        if (level().isClientSide()) {
            for (int i = 0; i < 2; i++) {
                PsiFx.sparkle(level(), getX(), getY(), getZ(), 0.3F, 0.4F, 0.9F,
                        (float) (random.nextGaussian() * 0.01D), (float) (random.nextGaussian() * 0.01D),
                        (float) (random.nextGaussian() * 0.01D), 4F * Mth.clamp(getEnergy() / 20000F, 0.5F, 1.5F), 6);
            }
        }
    }

    private void impartTo(Player target) {
        int energy = getEnergy();
        energy -= PsiPlayerHelper.addPsi(target, energy);
        if (energy > 0) {
            energy -= CellInventory.fill(target, energy);
        }
        if (energy > 0) {
            refund(energy); // the player filled up while the flare was flying
        }
        entityData.set(DATA_ENERGY, 0);
    }

    private void refund(int energy) {
        if (energy <= 0 || source == null || !level().isLoaded(source)) {
            return;
        }
        PsiProvider provider = level().getCapability(PsioCapabilities.PSI_PROVIDER, source, null);
        if (provider != null) {
            provider.receivePsiEnergy(energy, false);
        }
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        // never saved
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        // never saved
    }
}
