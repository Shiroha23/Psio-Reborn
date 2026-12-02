package io.github.shiroha23.psio.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import com.mojang.math.Axis;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import vazkii.psi.api.PsiAPI;

/**
 * The three spinning spell-circle rings drawn behind a charger's cell slot. They spin faster and get more
 * saturated the fuller the cell is, and slowly cycle through hues while charging.
 */
public class MagicCircleRenderer {

    private static final ResourceLocation[] RINGS = {
            PsiAPI.location("textures/misc/spell_circle0.png"),
            PsiAPI.location("textures/misc/spell_circle1.png"),
            PsiAPI.location("textures/misc/spell_circle2.png"),
    };
    private static final int SIZE = 64;

    private final float[] angles = new float[3];
    private float hue;
    private float lastTime = Float.NaN;

    /** Advances the animation. {@code time} is game time plus partial tick. */
    public void tick(float charge, float time) {
        if (Float.isNaN(lastTime)) {
            lastTime = time;
        }
        float dt = Math.max(0F, time - lastTime);
        lastTime = time;
        hue = (hue + charge * dt / 90F) % 1F;
        for (int i = 0; i < angles.length; i++) {
            angles[i] = (angles[i] + charge * dt * (i + 1)) % 360F;
        }
    }

    public void reset() {
        hue = 0F;
        lastTime = Float.NaN;
        angles[0] = angles[1] = angles[2] = 0F;
    }

    /** Draws the rings centred on ({@code cx}, {@code cy}). */
    public void render(GuiGraphics graphics, int cx, int cy, float charge) {
        int rgb = Mth.hsvToRgb(hue, charge, 0.5F + 0.5F * charge);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(((rgb >> 16) & 0xFF) / 255F, ((rgb >> 8) & 0xFF) / 255F, (rgb & 0xFF) / 255F, 1F);
        PoseStack pose = graphics.pose();
        for (int i = 0; i < RINGS.length; i++) {
            float sign = (i % 2 == 0) ? 1F : -1F;
            pose.pushPose();
            pose.translate(cx, cy, 0F);
            pose.mulPose(Axis.ZP.rotationDegrees(angles[i] * sign));
            graphics.blit(RINGS[i], -SIZE / 2, -SIZE / 2, 0, 0, SIZE, SIZE, SIZE, SIZE);
            pose.popPose();
        }
        graphics.setColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    /**
     * Draws the rings flat in the world, centred on the current pose origin. {@code scale} is the full diameter
     * in blocks; each ring is lifted a little above the previous one to avoid z-fighting.
     */
    public void render3d(PoseStack pose, MultiBufferSource buffers, float scale, float charge) {
        int rgb = Mth.hsvToRgb(hue, charge, 0.5F + 0.5F * charge);
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        float half = scale / 2F;
        for (int i = 0; i < RINGS.length; i++) {
            float sign = (i % 2 == 0) ? 1F : -1F;
            pose.pushPose();
            pose.translate(0F, i * 0.0125F * scale, 0F);
            pose.mulPose(Axis.YP.rotationDegrees(angles[i] * sign));
            VertexConsumer vc = buffers.getBuffer(RenderType.entityTranslucent(RINGS[i]));
            PoseStack.Pose last = pose.last();
            vertex(vc, last, -half, -half, 0F, 0F, r, g, b);
            vertex(vc, last, -half, half, 0F, 1F, r, g, b);
            vertex(vc, last, half, half, 1F, 1F, r, g, b);
            vertex(vc, last, half, -half, 1F, 0F, r, g, b);
            pose.popPose();
        }
    }

    private static void vertex(VertexConsumer vc, PoseStack.Pose pose, float x, float z, float u, float v, int r, int g, int b) {
        vc.addVertex(pose, x, 0F, z).setColor(r, g, b, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0F, 1F, 0F);
    }
}
