package io.github.shiroha23.psio;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Startup config ({@code config/psio-startup.toml}). Read once before registration, so changes need a restart.
 * Must be set identically on server and clients.
 */
public final class PsioStartupConfig {

    public static final ModConfigSpec SPEC;

    public static final ModConfigSpec.BooleanValue ENABLE_DRAW_ENERGY;
    public static final ModConfigSpec.BooleanValue ENABLE_FLUX_RESONATOR;
    public static final ModConfigSpec.BooleanValue ENABLE_BLOOD_RESONATOR;
    public static final ModConfigSpec.BooleanValue ENABLE_STARLIGHT_RESONATOR;
    public static final ModConfigSpec.BooleanValue ENABLE_EMBER_RESONATOR;
    public static final ModConfigSpec.BooleanValue ENABLE_ESSENTIA_RESONATOR;
    public static final ModConfigSpec.BooleanValue ENABLE_MANA_RESONATOR;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.comment("Content toggles. Server and clients must use the same values.").push("content");
        ENABLE_DRAW_ENERGY = b.comment("Whether to register the \"Trick: Draw Energy\" spell piece.")
                .define("enableTrickDrawEnergy", true);
        ENABLE_FLUX_RESONATOR = b.comment("Whether to register the Flux Resonator (Forge Energy -> Psi).")
                .define("enableFluxResonator", true);
        ENABLE_BLOOD_RESONATOR = b.comment("Whether to register the Sanguine Psiogenesis Device (needs Neo Vitae).")
                .define("enableBloodResonator", true);
        ENABLE_STARLIGHT_RESONATOR = b.comment("Whether to register the Cold Light Projector (needs Astral Sorcery).")
                .define("enableStarlightResonator", true);
        ENABLE_EMBER_RESONATOR = b.comment("Whether to register the Psionic Induction Cage (needs Embers Re-Ignited).")
                .define("enableEmberResonator", true);
        ENABLE_ESSENTIA_RESONATOR = b.comment("Whether to register the Potentia Inverter (needs Thaumaturge).")
                .define("enableEssentiaResonator", true);
        ENABLE_MANA_RESONATOR = b.comment("Whether to register the Psionic Lensing Pedestal (needs Botania Revived).")
                .define("enableManaResonator", true);
        b.pop();
        SPEC = b.build();
    }

    private PsioStartupConfig() {
    }
}
