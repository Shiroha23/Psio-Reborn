package io.github.shiroha23.psio.compat.embers;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.block.PsiChargerBlock;
import io.github.shiroha23.psio.compat.GeneratorRegistrar;
import io.github.shiroha23.psio.compat.PsioCompatContent;
import com.rekindled.embers.api.capabilities.EmbersCapabilities;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/**
 * Embers Re-Ignited integration: the Psionic Induction Cage. Only class-loaded when Embers is present.
 */
public final class EmbersCompat {

    public static final String MOD_ID = "embers";

    @SuppressWarnings("NotNullFieldNotInitialized")
    public static GeneratorRegistrar<EmberResonatorBlockEntity> GENERATOR;

    public static void init(IEventBus bus) {
        Psio.LOGGER.info("Embers found, adding the Psionic Induction Cage.");
        GENERATOR = new GeneratorRegistrar<>(bus, "ember_resonator", MapColor.COLOR_ORANGE, SoundType.METAL,
                EmberResonatorBlockEntity::new, PsiChargerBlock.Interaction.IN_WORLD,
                "tooltip.psio.charger.ember", PsiChargerBlock.box(2, 0, 2, 14, 11, 14));
        PsioCompatContent.emberBlockEntity = GENERATOR.blockEntity;
        bus.addListener(EmbersCompat::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var type = GENERATOR.blockEntity.get();
        event.registerBlockEntity(PsioCapabilities.PSI_PROVIDER, type, (be, side) -> be.getPsiProvider());
        event.registerBlockEntity(EmbersCapabilities.EMBER_BLOCK_CAPABILITY, type, (be, side) -> be.getEmber());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be.getAutomationSlot());
    }

    private EmbersCompat() {
    }
}
