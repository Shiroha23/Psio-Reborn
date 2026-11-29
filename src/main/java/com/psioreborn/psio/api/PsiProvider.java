package com.psioreborn.psio.api;

/**
 * A block that holds PSI energy which can be pulled out by "Trick: Draw Energy".
 * Exposed through {@link PsioCapabilities#PSI_PROVIDER}.
 */
public interface PsiProvider {

    int getPsiEnergy();

    int getPsiEnergyMax();

    int extractPsiEnergy(int amount, boolean simulate);

    /**
     * Puts PSI back into the block, e.g. what a Draw Energy flare could not deliver.
     *
     * @return the amount accepted
     */
    default int receivePsiEnergy(int amount, boolean simulate) {
        return 0;
    }
}
