package io.github.shiroha23.psio.compat.botania;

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
import velrondevs.botania.api.BotaniaCapabilities;

/**
 * Botania integration: the Psionic Lensing Pedestal. Built against Botania Revived, the community 1.21.1 port.
 * It shares the mod id "botania" with official Botania but uses different packages, so {@code Psio} checks for
 * Revived's classes, not just the mod id, before this class is ever loaded.
 */
public final class BotaniaCompat {

    public static final String MOD_ID = "botania";
    /** A class only Botania Revived has; checked from {@code Psio} before this class is ever loaded. */
    public static final String REVIVED_API = "velrondevs.botania.api.BotaniaCapabilities";

    @SuppressWarnings("NotNullFieldNotInitialized")
    public static GeneratorRegistrar<ManaResonatorBlockEntity> GENERATOR;

    public static void init(IEventBus bus) {
        Psio.LOGGER.info("Botania Revived found, adding the Psionic Lensing Pedestal.");
        GENERATOR = new GeneratorRegistrar<>(bus, "mana_resonator", MapColor.STONE, SoundType.STONE,
                ManaResonatorBlockEntity::new, PsiChargerBlock.Interaction.IN_WORLD,
                "tooltip.psio.charger.botania_mana", PsiChargerBlock.box(0, 0, 0, 16, 13, 16));
        PsioCompatContent.manaBlockEntity = GENERATOR.blockEntity;
        bus.addListener(BotaniaCompat::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var type = GENERATOR.blockEntity.get();
        event.registerBlockEntity(PsioCapabilities.PSI_PROVIDER, type, (be, side) -> be.getPsiProvider());
        event.registerBlockEntity(BotaniaCapabilities.MANA_RECEIVER, type, (be, side) -> be);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be.getAutomationSlot());
    }

    private BotaniaCompat() {
    }
}
