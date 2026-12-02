package io.github.shiroha23.psio.compat.astral;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.blockentity.FluidChargerBlockEntity;
import hellfirepvp.astralsorcery.common.lib.FluidsAS;
import hellfirepvp.astralsorcery.common.tile.TileChalice;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import io.github.shiroha23.psio.client.PsiFx;

import java.util.List;

/**
 * Cold Light Projector: turns liquid starlight into Psi. Besides pipes and buckets, it slowly pulls starlight from
 * nearby chalices, like the original mod. The cell sits on top of the machine.
 */
public class StarlightResonatorBlockEntity extends FluidChargerBlockEntity {

    public static final TagKey<Fluid> LIQUID_STARLIGHT = TagKey.create(Registries.FLUID, Psio.id("liquid_starlight"));
    private static final int CHALICE_RANGE = 16;
    private static final float CHALICE_CHANCE = 0.05F;

    public StarlightResonatorBlockEntity(BlockPos pos, BlockState state) {
        super(AstralCompat.GENERATOR.blockEntity.get(), pos, state, PsioConfig.STARLIGHT, LIQUID_STARLIGHT);
    }

    @Override
    protected void generate() {
        if (level != null && level.random.nextFloat() < CHALICE_CHANCE) {
            pullFromChalice();
        }
        super.generate();
    }

    private void pullFromChalice() {
        int missing = tank.getCapacity() - tank.getFluidAmount();
        if (missing <= 0) {
            return;
        }
        FluidStack probe = FluidsAS.LIQUID_STARLIGHT.stack(1);
        // Astral Sorcery's own finder: chalices within range that hold starlight and are in plain view
        List<TileChalice> chalices = TileChalice.findNearbyChalicesContaining(level, worldPosition, probe, CHALICE_RANGE);
        if (chalices.isEmpty()) {
            return;
        }
        TileChalice chalice = chalices.get(level.random.nextInt(chalices.size()));
        IFluidHandler chaliceTank = chalice.getTankView();
        FluidStack drained = chaliceTank.drain(probe.copyWithAmount(missing), IFluidHandler.FluidAction.EXECUTE);
        if (!drained.isEmpty()) {
            tank.fill(drained, IFluidHandler.FluidAction.EXECUTE);
        }
    }

    @Override
    protected boolean syncsToClient() {
        return true;
    }

    @Override
    public void clientTick() {
        if (level == null || psi <= 0) {
            return;
        }
        float frac = psi / (float) Math.max(1, getPsiCapacity());
        PsiFx.wisp(level,
                worldPosition.getX() + 0.5D + level.random.nextGaussian() * 0.05D,
                worldPosition.getY() + 0.1D,
                worldPosition.getZ() + 0.5D + level.random.nextGaussian() * 0.05D,
                0.3F, 0.4F, 0.9F, 0.05F + frac * 0.15F, 0F, 0.025F, 0F, 1F);
    }
}
