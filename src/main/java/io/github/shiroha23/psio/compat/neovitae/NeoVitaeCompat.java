package io.github.shiroha23.psio.compat.neovitae;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.block.PsiChargerBlock;
import io.github.shiroha23.psio.compat.GeneratorRegistrar;
import io.github.shiroha23.psio.compat.PsioCompatContent;
import io.github.shiroha23.psio.menu.ChargerMenu;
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
 * Neo Vitae (Blood Magic) integration: the Sanguine Psiogenesis Device. Only class-loaded when Neo Vitae is present.
 */
public final class NeoVitaeCompat {

    public static final String MOD_ID = "neovitae";

    @SuppressWarnings("NotNullFieldNotInitialized")
    public static GeneratorRegistrar<BloodResonatorBlockEntity> GENERATOR;
    @Nullable
    static DeferredHolder<MenuType<?>, MenuType<ChargerMenu>> menu;

    public static void init(IEventBus bus) {
        Psio.LOGGER.info("Neo Vitae found, adding the Sanguine Psiogenesis Device.");
        GENERATOR = new GeneratorRegistrar<>(bus, "blood_resonator", MapColor.COLOR_RED, SoundType.STONE,
                BloodResonatorBlockEntity::new, PsiChargerBlock.Interaction.MENU,
                "tooltip.psio.charger.life_essence", Shapes.block());
        menu = GENERATOR.withMenu("blood_resonator", true);
        PsioCompatContent.bloodMenu = menu;
        bus.addListener(NeoVitaeCompat::registerCapabilities);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        var type = GENERATOR.blockEntity.get();
        event.registerBlockEntity(PsioCapabilities.PSI_PROVIDER, type, (be, side) -> be.getPsiProvider());
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (be, side) -> be.getFluidHandler());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, (be, side) -> be.getAutomationSlot());
    }

    private NeoVitaeCompat() {
    }
}
