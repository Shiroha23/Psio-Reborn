package io.github.shiroha23.psio.compat.astral;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.block.PsiChargerBlock;
import io.github.shiroha23.psio.compat.GeneratorRegistrar;
import io.github.shiroha23.psio.compat.PsioCompatContent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Astral Sorcery integration: the Cold Light Projector. Only class-loaded when Astral Sorcery is present.
 */
public final class AstralCompat {

    public static final String MOD_ID = "astralsorcery";

    @SuppressWarnings("NotNullFieldNotInitialized")
    public static GeneratorRegistrar<StarlightResonatorBlockEntity> GENERATOR;

    public static void init(IEventBus bus) {
        Psio.LOGGER.info("Astral Sorcery found, adding the Cold Light Projector.");
        GENERATOR = new GeneratorRegistrar<>(bus, "starlight_resonator", MapColor.QUARTZ, SoundType.STONE,
                StarlightResonatorBlockEntity::new, PsiChargerBlock.Interaction.IN_WORLD,
                "tooltip.psio.charger.starlight", PsiChargerBlock.box(0, 0, 0, 16, 12, 16));
        PsioCompatContent.starlightBlockEntity = GENERATOR.blockEntity;
        bus.addListener(AstralCompat::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var type = GENERATOR.blockEntity.get();
        event.registerBlockEntity(PsioCapabilities.PSI_PROVIDER, type, (be, side) -> be.getPsiProvider());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (be, side) -> be.getFluidHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be.getAutomationSlot());
    }

    private AstralCompat() {
    }
}
