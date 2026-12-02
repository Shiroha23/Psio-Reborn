package io.github.shiroha23.psio.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.shiroha23.psio.api.PsiCell;
import io.github.shiroha23.psio.api.PsioCapabilities;
import io.github.shiroha23.psio.blockentity.PsiChargerBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Renders a charger's cell floating and spinning above it, plus the spell circle underneath that spins up as the
 * cell fills, like the original mod's in-world chargers.
 */
public class InWorldChargerRenderer<T extends PsiChargerBlockEntity> implements BlockEntityRenderer<T> {

    private final ItemRenderer itemRenderer;
    private final double circleAltitude;
    private final float circleScale;
    private final double itemAltitude;
    private final double itemBob;
    private final float itemScale;
    private final Map<PsiChargerBlockEntity, MagicCircleRenderer> circles = new WeakHashMap<>();

    public InWorldChargerRenderer(BlockEntityRendererProvider.Context ctx, double circleAltitude, float circleScale,
                                  double itemAltitude, double itemBob, float itemScale) {
        this.itemRenderer = ctx.getItemRenderer();
        this.circleAltitude = circleAltitude;
        this.circleScale = circleScale;
        this.itemAltitude = itemAltitude;
        this.itemBob = itemBob;
        this.itemScale = itemScale;
    }

    @Override
    public void render(T be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (be.getLevel() == null) {
            return;
        }
        ItemStack stack = be.getInputSlot().getStackInSlot(0);
        PsiCell cell = stack.isEmpty() ? null : stack.getCapability(PsioCapabilities.PSI_CELL);
        float time = (be.getLevel().getGameTime() % 24000L) + partialTick;

        MagicCircleRenderer circle = circles.computeIfAbsent(be, k -> new MagicCircleRenderer());
        float charge = cell == null ? 0F : cell.getChargeFraction();
        if (cell != null) {
            circle.tick(charge, time);
        } else {
            circle.reset();
        }
        pose.pushPose();
        pose.translate(0.5D, circleAltitude, 0.5D);
        circle.render3d(pose, buffers, circleScale, charge);
        pose.popPose();

        if (!stack.isEmpty()) {
            float ticks = time + (be.getBlockPos().getX() + be.getBlockPos().getY() + be.getBlockPos().getZ());
            pose.pushPose();
            pose.translate(0.5D, itemAltitude + itemBob * Mth.sin(ticks / 12F), 0.5D);
            pose.scale(itemScale, itemScale, itemScale);
            pose.mulPose(Axis.YP.rotation(ticks / 14F));
            itemRenderer.renderStatic(stack, ItemDisplayContext.GROUND, light, overlay, pose, buffers, be.getLevel(), 0);
            pose.popPose();
        }
    }
}
