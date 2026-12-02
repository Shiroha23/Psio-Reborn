package io.github.shiroha23.psio.spell;

import io.github.shiroha23.psio.PsioConfig;
import io.github.shiroha23.psio.api.PsiProvider;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.entity.PsiFlareEntity;
import io.github.shiroha23.psio.registry.PsioRegistries;
import io.github.shiroha23.psio.util.CellInventory;
import io.github.shiroha23.psio.util.PsiPlayerHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ModConfigSpec;
import vazkii.psi.api.internal.Vector3;
import vazkii.psi.api.spell.EnumSpellStat;
import vazkii.psi.api.spell.Spell;
import vazkii.psi.api.spell.SpellCompilationException;
import vazkii.psi.api.spell.SpellContext;
import vazkii.psi.api.spell.SpellMetadata;
import vazkii.psi.api.spell.SpellParam;
import vazkii.psi.api.spell.SpellRuntimeException;
import vazkii.psi.api.spell.StatLabel;
import vazkii.psi.api.spell.param.ParamNumber;
import vazkii.psi.api.spell.param.ParamVector;
import vazkii.psi.api.spell.piece.PieceTrick;

/**
 * Trick: Draw Energy — pulls Psi out of a Psi-storing block (e.g. a Flux Resonator) and sends it to the caster
 * as a homing flare, which refills their Psi bar and then their cells.
 */
public class PieceTrickDrawEnergy extends PieceTrick {

    public static final String NAME = "trick_draw_energy";

    private SpellParam<Vector3> position;
    private SpellParam<Number> maxDraw;

    public PieceTrickDrawEnergy(Spell spell) {
        super(spell);
        setStatLabel(EnumSpellStat.POTENCY, new StatLabel(SpellParam.GENERIC_NAME_MAX, true)
                .div(factor(PsioConfig.DRAW_ENERGY_FACTOR_POTENCY)).ceil());
        setStatLabel(EnumSpellStat.COST, new StatLabel(SpellParam.GENERIC_NAME_MAX, true)
                .div(factor(PsioConfig.DRAW_ENERGY_FACTOR_COST)).ceil());
    }

    @Override
    public void initParams() {
        addParam(position = new ParamVector(SpellParam.GENERIC_NAME_POSITION, SpellParam.BLUE, false, false));
        addParam(maxDraw = new ParamNumber(SpellParam.GENERIC_NAME_MAX, SpellParam.RED, false, true));
    }

    @Override
    public void addToMetadata(SpellMetadata meta) throws SpellCompilationException {
        super.addToMetadata(meta);
        Double max = this.<Double>getParamEvaluation(maxDraw);
        if (max == null || max <= 0) {
            throw new SpellCompilationException(SpellCompilationException.NON_POSITIVE_VALUE, x, y);
        }
        meta.addStat(EnumSpellStat.POTENCY, (int) Math.ceil(max / factor(PsioConfig.DRAW_ENERGY_FACTOR_POTENCY)));
        meta.addStat(EnumSpellStat.COST, (int) Math.ceil(max / factor(PsioConfig.DRAW_ENERGY_FACTOR_COST)));
    }

    /** Live value of the (server-synced) config, or its default before a world is loaded. */
    private static double factor(ModConfigSpec.DoubleValue value) {
        return PsioConfig.SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    @Override
    public Object execute(SpellContext context) throws SpellRuntimeException {
        Vector3 pos = this.getParamValue(context, position);
        if (pos == null) {
            throw new SpellRuntimeException(SpellRuntimeException.NULL_VECTOR);
        }
        if (!context.isInRadius(pos)) {
            throw new SpellRuntimeException(SpellRuntimeException.OUTSIDE_RADIUS);
        }
        Number maxVal = this.getParamValue(context, maxDraw);
        int max = maxVal == null ? 0 : (int) Math.floor(maxVal.doubleValue());
        if (max <= 0) {
            throw new SpellRuntimeException(SpellRuntimeException.NON_POSITIVE_VALUE);
        }

        Player caster = context.caster;
        Level level = caster.level();
        if (level.isClientSide()) {
            return null;
        }
        BlockPos blockPos = pos.toBlockPos();
        PsiProvider provider = level.getCapability(PsioCapabilities.PSI_PROVIDER, blockPos, null);
        if (provider == null) {
            return null;
        }

        long room = (long) PsiPlayerHelper.missingPsi(caster) + CellInventory.freeSpace(caster);
        int toDraw = (int) Math.min(max, Math.min(Integer.MAX_VALUE, room));
        int extracted = provider.extractPsiEnergy(toDraw, false);
        if (extracted > 0) {
            level.addFreshEntity(new PsiFlareEntity(level, blockPos, caster, extracted));
            level.playSound(null, blockPos, PsioRegistries.DRAW_PSI.get(), SoundSource.PLAYERS,
                    0.5F, 1F + level.random.nextFloat());
        }
        return null;
    }
}
