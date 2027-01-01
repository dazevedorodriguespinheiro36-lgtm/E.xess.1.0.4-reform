package com.exess.mod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Desenha o PNG como uma figura plana que sempre olha para a camera. */
public class BillboardRenderer<T extends Entity> extends EntityRenderer<T> {
    private final ResourceLocation texture;
    private final float width;
    private final float height;

    public BillboardRenderer(EntityRendererProvider.Context ctx, ResourceLocation texture, float width, float height) {
        super(ctx);
        this.texture = texture;
        this.width = width;
        this.height = height;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return texture;
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffer, int light) {
        pose.pushPose();
        pose.mulPose(this.entityRenderDispatcher.cameraOrientation());
        pose.mulPose(Axis.YP.rotationDegrees(180.0F));
        PoseStack.Pose last = pose.last();
        Matrix4f m = last.pose();
        Matrix3f n = last.normal();
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));
        float hw = width / 2.0F;
        vertex(vc, m, n, -hw, 0.0F, 0.0F, 1.0F, light);
        vertex(vc, m, n, hw, 0.0F, 1.0F, 1.0F, light);
        vertex(vc, m, n, hw, height, 1.0F, 0.0F, light);
        vertex(vc, m, n, -hw, height, 0.0F, 0.0F, light);
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffer, light);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float u, float v, int light) {
        vc.vertex(m, x, y, 0.0F).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(n, 0.0F, 1.0F, 0.0F).endVertex();
    }
}
