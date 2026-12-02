package io.github.shiroha23.psio.compat.botania;

import io.github.shiroha23.psio.util.PsioText;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import velrondevs.botania.api.BotaniaClientCapabilities;
import velrondevs.botania.api.block.WandHUD;

/**
 * Client side of the Botania integration: the Wand of the Forest HUD over the pedestal, like the original mod's.
 * Only class-loaded on the client when Botania Revived is present.
 */
public final class BotaniaClientCompat {

    private static final int MANA_COLOR = 0x00C6FF;

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(BotaniaClientCapabilities.WAND_HUD, BotaniaCompat.GENERATOR.blockEntity.get(),
                (be, ctx) -> new Hud(be));
    }

    private record Hud(ManaResonatorBlockEntity be) implements WandHUD {
        @Override
        public void renderHUD(GuiGraphics graphics, Minecraft mc) {
            int x = mc.getWindow().getGuiScaledWidth() / 2;
            int y = mc.getWindow().getGuiScaledHeight() / 2 + 8;
            Component title = be.getBlockState().getBlock().getName().withStyle(ChatFormatting.WHITE);
            Component mana = PsioText.fraction(be.getCurrentMana(), be.getSourceCapacity(), "")
                    .withStyle(style -> style.withColor(MANA_COLOR));
            Component psi = PsioText.psiEnergy(be.getPsi(), be.getPsiCapacity());
            graphics.drawCenteredString(mc.font, title, x, y, 0xFFFFFF);
            graphics.drawCenteredString(mc.font, Component.translatable("hud.psio.mana", mana), x, y + 10, MANA_COLOR);
            graphics.drawCenteredString(mc.font, psi, x, y + 20, 0xFFFFFF);
        }
    }

    private BotaniaClientCompat() {
    }
}
