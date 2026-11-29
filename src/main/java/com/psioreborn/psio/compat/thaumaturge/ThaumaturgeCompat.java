package com.psioreborn.psio.compat.thaumaturge;

import com.leclowndu93150.thaumaturge.api.essentia.EssentiaCapabilities;
import com.psioreborn.psio.Psio;
import com.psioreborn.psio.api.PsioCapabilities;
import com.psioreborn.psio.block.PsiChargerBlock;
import com.psioreborn.psio.compat.GeneratorRegistrar;
import com.psioreborn.psio.compat.PsioCompatContent;
import com.psioreborn.psio.menu.ChargerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

/**
 * Thaumaturge integration: the Potentia Inverter. Only class-loaded when Thaumaturge is present.
 * Psio talks to Thaumaturge only through its public API at runtime and ships none of its code.
 */
public final class ThaumaturgeCompat {

    public static final String MOD_ID = "thaumaturge";

    @SuppressWarnings("NotNullFieldNotInitialized")
    public static GeneratorRegistrar<EssentiaResonatorBlockEntity> GENERATOR;
    @Nullable
    static DeferredHolder<MenuType<?>, MenuType<ChargerMenu>> menu;

    public static void init(IEventBus bus) {
        Psio.LOGGER.info("Thaumaturge found, adding the Potentia Inverter.");
        GENERATOR = new GeneratorRegistrar<>(bus, "essentia_resonator", MapColor.COLOR_PURPLE, SoundType.METAL,
                EssentiaResonatorBlockEntity::new, PsiChargerBlock.Interaction.MENU,
                "tooltip.psio.charger.essentia", Shapes.block());
        menu = GENERATOR.withMenu("essentia_resonator", false);
        PsioCompatContent.essentiaMenu = menu;
        bus.addListener(ThaumaturgeCompat::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var type = GENERATOR.blockEntity.get();
        event.registerBlockEntity(PsioCapabilities.PSI_PROVIDER, type, (be, side) -> be.getPsiProvider());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be.getAutomationSlot());
        EssentiaCapabilities.registerConduit(event, type, (be, side) -> be);
    }

    private ThaumaturgeCompat() {
    }
}
