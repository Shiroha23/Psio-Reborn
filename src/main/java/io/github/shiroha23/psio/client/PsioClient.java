package io.github.shiroha23.psio.client;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import io.github.shiroha23.psio.compat.PsioCompatContent;
import io.github.shiroha23.psio.client.model.ConnectedGlassModel;
import io.github.shiroha23.psio.registry.PsioRegistries;
import io.github.shiroha23.psio.spell.PieceTrickDrawEnergy;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.resources.model.Material;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import vazkii.psi.api.ClientPsiAPI;

@Mod(value = Psio.MOD_ID, dist = Dist.CLIENT)
public final class PsioClient {

    private static final DeferredRegister<Material> SPELL_PIECE_MATERIALS =
            DeferredRegister.create(ClientPsiAPI.SPELL_PIECE_MATERIAL, Psio.MOD_ID);

    static {
        // Texture lives at assets/psio/textures/spell/trick_draw_energy.png (Psi adds the "spell" dir to the block atlas)
        SPELL_PIECE_MATERIALS.register(PieceTrickDrawEnergy.NAME,
                () -> new Material(InventoryMenu.BLOCK_ATLAS, Psio.id("spell/" + PieceTrickDrawEnergy.NAME)));
    }

    public PsioClient(IEventBus modBus) {
        SPELL_PIECE_MATERIALS.register(modBus);
        modBus.addListener(PsioClient::registerScreens);
        modBus.addListener(PsioClient::registerRenderers);
        modBus.addListener(PsioClient::registerModelLoaders);
        modBus.addListener(PsioClient::registerClientCapabilities);
    }

    /** Decided when the event fires: the common mod class may be constructed after this one. */
    private static void registerClientCapabilities(RegisterCapabilitiesEvent event) {
        if (PsioCompatContent.manaBlockEntity != null) {
            // the Wand of the Forest HUD over the Psionic Lensing Pedestal (client-only capability)
            io.github.shiroha23.psio.compat.botania.BotaniaClientCompat.registerCapabilities(event);
        }
    }

    private static void registerModelLoaders(ModelEvent.RegisterGeometryLoaders event) {
        event.register(ConnectedGlassModel.LOADER_ID, ConnectedGlassModel.LOADER);
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        if (PsioRegistries.FLUX_RESONATOR_MENU.isBound()) {
            ChargerScreen.register(event, PsioRegistries.FLUX_RESONATOR_MENU.get(),
                    ChargerScreen.DEFAULT_BACKGROUND, "energy_bar", "FE");
        }
        if (PsioCompatContent.bloodMenu != null) {
            ChargerScreen.register(event, PsioCompatContent.bloodMenu.get(),
                    Psio.id("textures/gui/blood_resonator.png"), "blood_bar", "EV");
        }
        if (PsioCompatContent.essentiaMenu != null) {
            ChargerScreen.register(event, PsioCompatContent.essentiaMenu.get(),
                    ChargerScreen.DEFAULT_BACKGROUND, "essentia_bar", "Ess");
        }
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(PsioRegistries.PSI_FLARE.get(), NoopRenderer::new);
        // values from the original mod: circle altitude/scale, item altitude/bob/scale
        if (PsioCompatContent.starlightBlockEntity != null) {
            registerInWorld(event, PsioCompatContent.starlightBlockEntity.get(), 0.875D, 1.25F, 0.975D, 0.05D, 1.25F);
        }
        if (PsioCompatContent.emberBlockEntity != null) {
            registerInWorld(event, PsioCompatContent.emberBlockEntity.get(), 0.75D, 1.15F, 0.9D, 0.05D, 1.25F);
        }
        if (PsioCompatContent.manaBlockEntity != null) {
            registerInWorld(event, PsioCompatContent.manaBlockEntity.get(), 0.91125D, 1.5F, 1.025D, 0.075D, 1.25F);
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends PsiChargerBlockEntity> void registerInWorld(EntityRenderersEvent.RegisterRenderers event,
                                                                         BlockEntityType<? extends PsiChargerBlockEntity> type,
                                                                         double circleY, float circleScale,
                                                                         double itemY, double itemBob, float itemScale) {
        event.registerBlockEntityRenderer((BlockEntityType<T>) type,
                ctx -> new InWorldChargerRenderer<>(ctx, circleY, circleScale, itemY, itemBob, itemScale));
    }
}
