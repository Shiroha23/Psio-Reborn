package io.github.shiroha23.psio.api;

/**
 * A block that holds Psi energy which can be pulled out by "Trick: Draw Energy".
 * Exposed through {@link PsioCapabilities#PSI_PROVIDER}.
 */
public interface PsiProvider {

    int getPsiEnergy();

    int getPsiEnergyMax();

    int extractPsiEnergy(int amount, boolean simulate);

    /**
     * Puts Psi back into the block, e.g. what a Draw Energy flare could not deliver.
     *
     * @return the amount accepted
     */
    default int receivePsiEnergy(int amount, boolean simulate) {
        return 0;
    }
}
