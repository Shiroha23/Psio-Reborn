package io.github.shiroha23.psio.item;

import io.github.shiroha23.psio.PsioConfig;
import net.neoforged.neoforge.common.ModConfigSpec;

public enum CellTier {
    TIER_1(1, PsioConfig.CELL_T1_CAPACITY),
    TIER_2(2, PsioConfig.CELL_T2_CAPACITY),
    TIER_3(3, PsioConfig.CELL_T3_CAPACITY),
    TIER_4(4, PsioConfig.CELL_T4_CAPACITY);

    public final int number;
    private final ModConfigSpec.IntValue capacity;

    CellTier(int number, ModConfigSpec.IntValue capacity) {
        this.number = number;
        this.capacity = capacity;
    }

    public int capacity() {
        return PsioConfig.SPEC.isLoaded() ? capacity.get() : capacity.getDefault();
    }

    public String id() {
        return "psi_cell_t" + number;
    }
}
