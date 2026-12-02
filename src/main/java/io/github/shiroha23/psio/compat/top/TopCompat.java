package io.github.shiroha23.psio.compat.top;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsiProvider;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.util.PsioText;
import mcjty.theoneprobe.api.IProbeHitData;
import mcjty.theoneprobe.api.IProbeInfo;
import mcjty.theoneprobe.api.IProbeInfoProvider;
import mcjty.theoneprobe.api.ITheOneProbe;
import mcjty.theoneprobe.api.ProbeMode;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.fml.InterModComms;

import java.util.function.Function;

/**
 * Shows the Psi buffer of any block exposing {@link PsioCapabilities#PSI_PROVIDER} in The One Probe.
 * Only class-loaded when TOP is present.
 */
public final class TopCompat {

    public static void sendIMC() {
        InterModComms.sendTo("theoneprobe", "getTheOneProbe", Registrar::new);
    }

    public static final class Registrar implements Function<ITheOneProbe, Void> {
        @Override
        public Void apply(ITheOneProbe top) {
            top.registerProvider(new PsiBufferProvider());
            Psio.LOGGER.info("Registered The One Probe provider.");
            return null;
        }
    }

    private static final class PsiBufferProvider implements IProbeInfoProvider {

        private static final ResourceLocation ID = Psio.id("psi_buffer");

        @Override
        public ResourceLocation getID() {
            return ID;
        }

        @Override
        public void addProbeInfo(ProbeMode mode, IProbeInfo info, Player player, Level level, BlockState state,
                                 IProbeHitData data) {
            PsiProvider provider = level.getCapability(PsioCapabilities.PSI_PROVIDER, data.getPos(), null);
            if (provider != null) {
                info.text(PsioText.psiEnergy(provider.getPsiEnergy(), provider.getPsiEnergyMax()));
            }
        }
    }

    private TopCompat() {
    }
}
