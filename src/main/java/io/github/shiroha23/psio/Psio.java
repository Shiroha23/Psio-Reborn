package io.github.shiroha23.psio;

import com.mojang.logging.LogUtils;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.compat.astral.AstralCompat;
import io.github.shiroha23.psio.compat.botania.BotaniaCompat;
import io.github.shiroha23.psio.compat.curios.CuriosCompat;
import io.github.shiroha23.psio.compat.embers.EmbersCompat;
import io.github.shiroha23.psio.compat.neovitae.NeoVitaeCompat;
import io.github.shiroha23.psio.compat.thaumaturge.ThaumaturgeCompat;
import io.github.shiroha23.psio.compat.top.TopCompat;
import io.github.shiroha23.psio.event.PsiCostHandler;
import io.github.shiroha23.psio.item.CreativeCellItem;
import io.github.shiroha23.psio.registry.PsioItems;
import io.github.shiroha23.psio.registry.PsioRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.slf4j.Logger;

@Mod(Psio.MOD_ID)
public final class Psio {

    public static final String MOD_ID = "psio";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Psio(IEventBus modBus, ModContainer container) {
        // the startup config is loaded right here, so it can gate registration below
        container.registerConfig(ModConfig.Type.STARTUP, PsioStartupConfig.SPEC);
        container.registerConfig(ModConfig.Type.SERVER, PsioConfig.SPEC);
        PsioRegistries.register(modBus);
        PsiCostHandler.registerPsiEvents();
        modBus.addListener(Psio::registerCapabilities);

        // optional generators, one per magic mod
        ModList mods = ModList.get();
        if (mods.isLoaded(NeoVitaeCompat.MOD_ID) && PsioStartupConfig.ENABLE_BLOOD_RESONATOR.get()) {
            NeoVitaeCompat.init(modBus);
        }
        if (mods.isLoaded(AstralCompat.MOD_ID) && PsioStartupConfig.ENABLE_STARLIGHT_RESONATOR.get()) {
            AstralCompat.init(modBus);
        }
        if (mods.isLoaded(EmbersCompat.MOD_ID) && PsioStartupConfig.ENABLE_EMBER_RESONATOR.get()) {
            EmbersCompat.init(modBus);
        }
        if (mods.isLoaded(ThaumaturgeCompat.MOD_ID) && PsioStartupConfig.ENABLE_ESSENTIA_RESONATOR.get()) {
            ThaumaturgeCompat.init(modBus);
        }
        // "botania" may also be official Botania (different packages); only Botania Revived is supported
        if (mods.isLoaded("botania") && PsioStartupConfig.ENABLE_MANA_RESONATOR.get()) {
            if (classExists("velrondevs.botania.api.BotaniaCapabilities")) {
                BotaniaCompat.init(modBus);
            } else {
                LOGGER.warn("A mod with id 'botania' is installed but it is not Botania Revived; the Psionic Lensing Pedestal is disabled.");
            }
        }

        if (ModList.get().isLoaded("curios")) {
            CuriosCompat.init();
        }
        if (ModList.get().isLoaded("theoneprobe")) {
            modBus.addListener((InterModEnqueueEvent e) -> TopCompat.sendIMC());
        }
    }

    private static boolean classExists(String name) {
        try {
            Class.forName(name, false, Psio.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        PsioItems.PSI_CELLS.values().forEach(holder ->
                event.registerItem(PsioCapabilities.PSI_CELL, (stack, ctx) -> holder.get().createCell(stack), holder));
        event.registerItem(PsioCapabilities.PSI_CELL,
                (stack, ctx) -> PsioItems.PSI_HYPOSTIM.get().createCell(stack), PsioItems.PSI_HYPOSTIM);
        event.registerItem(PsioCapabilities.PSI_CELL,
                (stack, ctx) -> CreativeCellItem.INFINITE, PsioItems.CREATIVE_CELL);

        if (!PsioRegistries.FLUX_RESONATOR_BE.isBound()) {
            return;
        }
        event.registerBlockEntity(PsioCapabilities.PSI_PROVIDER, PsioRegistries.FLUX_RESONATOR_BE.get(),
                (be, side) -> be.getPsiProvider());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, PsioRegistries.FLUX_RESONATOR_BE.get(),
                (be, side) -> be.getEnergyStorage());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, PsioRegistries.FLUX_RESONATOR_BE.get(),
                (be, side) -> be.getAutomationSlot());
    }
}
