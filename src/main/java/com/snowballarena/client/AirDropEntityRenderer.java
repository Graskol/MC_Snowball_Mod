package com.snowballarena.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.snowballarena.entity.AirDropEntity;
import com.snowballarena.registry.ModItems;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

public class AirDropEntityRenderer extends EntityRenderer<AirDropEntity> {
    private static final BlockState CRATE_GLASS = Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
    private static ItemStack mysteryIconStack;

    private final ItemRenderer itemRenderer;
    private final BlockRenderDispatcher blockRenderer;

    public AirDropEntityRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.itemRenderer = ctx.getItemRenderer();
        this.blockRenderer = ctx.getBlockRenderDispatcher();
    }

    @Override
    public void render(AirDropEntity entity, float entityYaw, float partialTicks,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        float time = entity.tickCount + partialTicks;
        float bob = (float) Math.sin(time * 0.12) * 0.16F;
        int fullBright = LightTexture.FULL_BRIGHT;

        // Glowing floating crate frame
        poseStack.pushPose();
        poseStack.translate(0.0, 0.55 + bob, 0.0);
        poseStack.mulPose(Axis.YP.rotationDegrees(time * 2.5F));

        // Translucent golden mystery crate casing
        poseStack.pushPose();
        poseStack.scale(0.88F, 0.88F, 0.88F);
        poseStack.translate(-0.5, -0.5, -0.5);
        this.blockRenderer.renderSingleBlock(
                CRATE_GLASS,
                poseStack,
                buffer,
                fullBright,
                OverlayTexture.NO_OVERLAY
        );
        poseStack.popPose();

        // Uniform glowing golden '?' icon so drop contents stay hidden as a blind box
        poseStack.pushPose();
        poseStack.scale(1.35F, 1.35F, 1.35F);
        if (mysteryIconStack == null) {
            mysteryIconStack = new ItemStack(ModItems.MYSTERY_DROP_ICON.get());
        }
        this.itemRenderer.renderStatic(
                mysteryIconStack,
                ItemDisplayContext.FIXED,
                fullBright,
                OverlayTexture.NO_OVERLAY,
                poseStack,
                buffer,
                entity.level(),
                entity.getId()
        );
        poseStack.popPose();

        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, fullBright);
    }

    @Override
    protected boolean shouldShowName(AirDropEntity entity) {
        return true;
    }

    @Override
    public ResourceLocation getTextureLocation(AirDropEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
