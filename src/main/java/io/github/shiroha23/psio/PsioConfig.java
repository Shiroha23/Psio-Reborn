package io.github.shiroha23.psio;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Server config (synced to clients). All values are read at runtime, so they can be changed without a restart.
 */
public final class PsioConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.IntValue PSI_STIM_CAPACITY;
    public static final ModConfigSpec.BooleanValue UNLOCK_ALL_ON_JOIN;
    public static final ModConfigSpec.BooleanValue CREATIVE_FREE_REGEN;
    public static final ModConfigSpec.BooleanValue CAD_REGEN_COSTS_CELLS;

    public static final ModConfigSpec.IntValue CELL_T1_CAPACITY;
    public static final ModConfigSpec.IntValue CELL_T2_CAPACITY;
    public static final ModConfigSpec.IntValue CELL_T3_CAPACITY;
    public static final ModConfigSpec.IntValue CELL_T4_CAPACITY;

    public static final ModConfigSpec.DoubleValue XP_PSI_FRACTION;
    public static final ModConfigSpec.DoubleValue XP_PSI_MULTIPLIER;

    public static final ModConfigSpec.DoubleValue DRAW_ENERGY_FACTOR_POTENCY;
    public static final ModConfigSpec.DoubleValue DRAW_ENERGY_FACTOR_COST;

    public static final Conversion FORGE_ENERGY;
    public static final Conversion LIFE_ESSENCE;
    public static final Conversion STARLIGHT;
    public static final Conversion EMBER;
    public static final Conversion ESSENTIA;
    public static final Conversion MANA;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();

        b.push("general");
        PSI_STIM_CAPACITY = b.comment("The amount of Psi energy contained in a Psi Stimulator.")
                .defineInRange("psiStimCapacity", 25000, 1, Integer.MAX_VALUE);
        UNLOCK_ALL_ON_JOIN = b.comment("Whether to unlock every Psi spell piece group for players when they join.",
                        "Note: Psi 1.21.1-109 does not load its piece-group advancements, so every piece is already",
                        "unlocked and this option currently has no visible effect. It is kept for future Psi versions.")
                .define("unlockAllOnJoin", true);
        CREATIVE_FREE_REGEN = b.comment("Whether players in creative mode regenerate Psi normally (without cells).")
                .define("creativeFreeRegen", true);
        CAD_REGEN_COSTS_CELLS = b.comment("Whether recharging a CAD's battery (overflow) also draws from Psi cells.",
                        "If false, CAD batteries recharge for free, like in the original 1.12 mod.")
                .define("cadRegenCostsCells", true);
        b.pop();

        b.push("psiCells");
        CELL_T1_CAPACITY = b.comment("Capacity of the tier 1 Psi Cell.").defineInRange("tier1Capacity", 80000, 1, Integer.MAX_VALUE);
        CELL_T2_CAPACITY = b.comment("Capacity of the tier 2 Psi-O Cell.").defineInRange("tier2Capacity", 240000, 1, Integer.MAX_VALUE);
        CELL_T3_CAPACITY = b.comment("Capacity of the tier 3 Psi-Dyne Cell.").defineInRange("tier3Capacity", 720000, 1, Integer.MAX_VALUE);
        CELL_T4_CAPACITY = b.comment("Capacity of the tier 4 Psi-Force Cell.").defineInRange("tier4Capacity", 2560000, 1, Integer.MAX_VALUE);
        b.pop();

        b.push("experience");
        XP_PSI_FRACTION = b.comment(
                        "The fraction of picked-up XP that is converted to Psi energy. Set to 0 to disable.",
                        "If a player's Psi is full, all XP is kept as XP regardless of this setting.",
                        "Careful: disabling this may lock new players out of Psi entirely!")
                .defineInRange("xpPsiFraction", 0.75D, 0D, 1D);
        XP_PSI_MULTIPLIER = b.comment("How much Psi energy one XP point is worth.")
                .defineInRange("xpPsiMultiplier", 150D, 1D, Double.MAX_VALUE);
        b.pop();

        b.push("trickDrawEnergy");
        DRAW_ENERGY_FACTOR_POTENCY = b.comment("potency = maxDraw / factorPotency")
                .defineInRange("factorPotency", 732D, 1D, Double.MAX_VALUE);
        DRAW_ENERGY_FACTOR_COST = b.comment("cost = maxDraw / factorCost")
                .defineInRange("factorCost", 52D, 1D, Double.MAX_VALUE);
        b.pop();

        b.comment("Conversion scheme for Forge Energy (Flux Resonator). By default, 32 FE = 1 Psi.").push("forgeEnergy");
        FORGE_ENERGY = new Conversion(b, 1D / 32D);
        b.pop();

        b.comment("Conversion scheme for Neo Vitae Essentia Vitae (Sanguine Psiogenesis Device). By default, 1 EV = 10 Psi.")
                .push("lifeEssence");
        LIFE_ESSENCE = new Conversion(b, 10D);
        b.pop();

        b.comment("Conversion scheme for Astral Sorcery liquid starlight (Cold Light Projector). By default, 1 mB = 5 Psi.")
                .push("starlight");
        STARLIGHT = new Conversion(b, 5D);
        b.pop();

        b.comment("Conversion scheme for Embers ember (Psionic Induction Cage). By default, 16 ember = 25 Psi.")
                .push("ember");
        EMBER = new Conversion(b, 25D / 16D);
        b.pop();

        b.comment("Conversion scheme for Thaumaturge potentia essentia (Potentia Inverter). By default, 1 essentia = 200 Psi.")
                .push("essentia");
        ESSENTIA = new Conversion(b, 200D);
        b.pop();

        b.comment("Conversion scheme for Botania mana (Psionic Lensing Pedestal). By default, 3 mana = 5 Psi.")
                .push("mana");
        MANA = new Conversion(b, 5D / 3D);
        b.pop();

        SPEC = b.build();
    }

    public static final class Conversion {
        public final ModConfigSpec.DoubleValue ratio;
        public final ModConfigSpec.IntValue psiBuffer;
        public final ModConfigSpec.IntValue maxConversionRate;

        Conversion(ModConfigSpec.Builder b, double defaultRatio) {
            ratio = b.comment("Conversion ratio from the source resource to Psi energy.")
                    .defineInRange("ratio", defaultRatio, 1e-9D, Double.MAX_VALUE);
            psiBuffer = b.comment("Size of the device's Psi buffer.")
                    .defineInRange("psiBuffer", 80000, 1, Integer.MAX_VALUE);
            maxConversionRate = b.comment("Maximum Psi produced per tick.")
                    .defineInRange("maxConversionRate", 5000, 1, Integer.MAX_VALUE);
        }

        /** Buffer size of the source resource, sized so it can fill the Psi buffer once. */
        public int sourceBuffer() {
            return (int) Math.min(Integer.MAX_VALUE, Math.ceil(get(psiBuffer) / get(ratio)));
        }

        public int sourceRate() {
            return (int) Math.min(Integer.MAX_VALUE, Math.ceil(get(maxConversionRate) / get(ratio)));
        }
    }

    /** Value of a config entry, or its default if the server config is not loaded (e.g. on the title screen). */
    public static <T> T get(ModConfigSpec.ConfigValue<T> value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private PsioConfig() {
    }
}
