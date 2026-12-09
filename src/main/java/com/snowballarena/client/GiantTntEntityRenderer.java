package com.snowballarena.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.snowballarena.entity.GiantTntEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class GiantTntEntityRenderer extends EntityRenderer<GiantTntEntity> {
    private static final BlockState TNT_STATE = Blocks.TNT.defaultBlockState();
    private final BlockRenderDispatcher blockRenderer;

    public GiantTntEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.blockRenderer = ctx.getBlockRenderDispatcher();
        this.shadowRadius = 0.7F;
    }

    @Override
    public void render(GiantTntEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        float visualScale = 0.9F + 0.55F * entity.getScale();
        poseStack.translate(0.0, 0.5 * visualScale, 0.0);
        float spin = (entity.tickCount + partialTicks) * 14.0F;
        poseStack.mulPose(Axis.YP.rotationDegrees(spin));
        poseStack.mulPose(Axis.XP.rotationDegrees(spin * 0.65F));
        poseStack.scale(visualScale, visualScale, visualScale);
        poseStack.translate(-0.5, -0.5, -0.5);

        int overlay = ((entity.tickCount / 4) % 2 == 0)
                ? OverlayTexture.pack(OverlayTexture.u(1.0F), 10)
                : OverlayTexture.NO_OVERLAY;

        this.blockRenderer.renderSingleBlock(
                TNT_STATE,
                poseStack,
                buffer,
                packedLight,
                overlay
        );

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(GiantTntEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
