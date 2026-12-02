package io.github.shiroha23.psio.api;

/**
 * An item that stores Psi energy which can be drained by the player to refill their Psi bar.
 * Exposed through {@link PsioCapabilities#PSI_CELL}.
 */
public interface PsiCell {

    int getStoredCharge();

    int getMaxCharge();

    default float getChargeFraction() {
        int max = getMaxCharge();
        return max <= 0 ? 0F : Math.min(1F, getStoredCharge() / (float) max);
    }

    /**
     * @return the amount of charge actually extracted
     */
    int extractCharge(int amount, boolean simulate);

    default boolean canReceiveCharge() {
        return true;
    }

    /**
     * @return the amount of charge actually inserted
     */
    int injectCharge(int amount, boolean simulate);

    void setCharge(int amount);
}
