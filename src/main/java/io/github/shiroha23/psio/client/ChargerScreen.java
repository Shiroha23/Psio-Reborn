package io.github.shiroha23.psio.client;

import io.github.shiroha23.psio.Psio;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.menu.ChargerMenu;
import io.github.shiroha23.psio.util.PsioText;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * GUI for every menu-based charger: the spinning spell circle behind the cell slot, a Psi bar and a bar for the
 * machine's source resource (FE, EV, essentia...).
 */
public class ChargerScreen extends AbstractContainerScreen<ChargerMenu> {

    public static final ResourceLocation DEFAULT_BACKGROUND = Psio.id("textures/gui/psi_charger.png");
    private static final ResourceLocation PSI_BAR = Psio.id("textures/gui/psi_bar.png");

    private static final int BAR_Y = 7;
    private static final int PSI_BAR_X = 165;
    private static final int SOURCE_BAR_X = 160;
    private static final int BAR_W = 4;
    private static final int BAR_H = 72;
    private static final int FILL_H = 70;
    /** Centre of the cell slot, where the magic circle is drawn. */
    private static final int CIRCLE_X = ChargerMenu.CELL_SLOT_X + 8;
    private static final int CIRCLE_Y = ChargerMenu.CELL_SLOT_Y + 8;

    private final ResourceLocation background;
    private final ResourceLocation sourceBar;
    private final String sourceUnit;
    private final MagicCircleRenderer circle = new MagicCircleRenderer();

    public ChargerScreen(ChargerMenu menu, Inventory inventory, Component title,
                         ResourceLocation background, ResourceLocation sourceBar, String sourceUnit) {
        super(menu, inventory, title);
        this.background = background;
        this.sourceBar = sourceBar;
        this.sourceUnit = sourceUnit;
        imageWidth = 176;
        imageHeight = 166;
        inventoryLabelY = imageHeight - 94;
    }

    /** Registers a charger screen for {@code type}. {@code sourceBar} is a 6x72 bar texture under textures/gui. */
    public static void register(RegisterMenuScreensEvent event, net.minecraft.world.inventory.MenuType<ChargerMenu> type,
                                ResourceLocation background, String sourceBar, String sourceUnit) {
        ResourceLocation bar = Psio.id("textures/gui/" + sourceBar + ".png");
        event.<ChargerMenu, ChargerScreen>register(type,
                (menu, inv, title) -> new ChargerScreen(menu, inv, title, background, bar, sourceUnit));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isOverBar(PSI_BAR_X, mouseX, mouseY)) {
            graphics.renderTooltip(font, PsioText.psiEnergy(menu.getPsi(), menu.getPsiMax()), mouseX, mouseY);
        } else if (isOverBar(SOURCE_BAR_X, mouseX, mouseY)) {
            graphics.renderTooltip(font, PsioText.fraction(menu.getSource(), menu.getSourceMax(), sourceUnit), mouseX, mouseY);
        }
    }

    private boolean isOverBar(int barX, int mouseX, int mouseY) {
        int x = leftPos + barX;
        int y = topPos + BAR_Y;
        return mouseX >= x && mouseX < x + BAR_W && mouseY >= y && mouseY < y + BAR_H;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(background, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        PsiCell cell = menu.getInputStack().getCapability(PsioCapabilities.PSI_CELL);
        if (cell != null) {
            float charge = cell.getChargeFraction();
            float time = minecraft != null && minecraft.level != null
                    ? (minecraft.level.getGameTime() % 24000L) + partialTick : 0F;
            circle.tick(charge, time);
            circle.render(graphics, leftPos + CIRCLE_X, topPos + CIRCLE_Y, charge);
        } else {
            circle.reset();
            circle.render(graphics, leftPos + CIRCLE_X, topPos + CIRCLE_Y, 0F);
        }
        drawBar(graphics, PSI_BAR, PSI_BAR_X, menu.getPsi(), menu.getPsiMax());
        drawBar(graphics, sourceBar, SOURCE_BAR_X, menu.getSource(), menu.getSourceMax());
    }

    /** Bar textures are 6x72: a 4x72 frame at u=0 and a 2x70 fill at u=4. */
    private void drawBar(GuiGraphics graphics, ResourceLocation texture, int barX, int value, int max) {
        int x = leftPos + barX;
        int y = topPos + BAR_Y;
        graphics.blit(texture, x, y, 0, 0, BAR_W, BAR_H, 6, 72);
        if (max > 0 && value > 0) {
            int h = Math.max(1, Math.round(FILL_H * Math.min(1F, value / (float) max)));
            graphics.blit(texture, x + 1, y + 1 + FILL_H - h, 4, FILL_H - h, 2, h, 6, 72);
        }
    }
}
