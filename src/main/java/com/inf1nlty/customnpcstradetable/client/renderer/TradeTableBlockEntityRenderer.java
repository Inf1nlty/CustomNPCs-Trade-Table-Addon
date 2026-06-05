package com.inf1nlty.customnpcstradetable.client.renderer;

import com.inf1nlty.customnpcstradetable.block.TradeTableBlock;
import com.inf1nlty.customnpcstradetable.block.tileentity.TradeTableBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import javax.annotation.Nonnull;

public class TradeTableBlockEntityRenderer implements BlockEntityRenderer<TradeTableBlockEntity> {

    private static final float ITEM_SURFACE_PITCH = 67.5F;
    private static final double ITEM_SURFACE_Y = 1.0375D;
    private static final double BLOCK_ITEM_SURFACE_Y = 1.1125D;
    private static final double ITEM_SURFACE_Z = 0.535D;
    private final ItemRenderer itemRenderer;

    public TradeTableBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(@Nonnull TradeTableBlockEntity blockEntity, float partialTick, @Nonnull PoseStack poseStack,
                       @Nonnull MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ItemStack cost = blockEntity.displayedCostStack();
        ItemStack result = blockEntity.displayedResultStack();
        if (cost.isEmpty() && result.isEmpty()) {
            return;
        }

        Direction facing = blockEntity.getBlockState().getValue(TradeTableBlock.FACING);
        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        poseStack.translate(-0.5D, 0.0D, -0.5D);

        renderStack(cost, 0.27D, poseStack, bufferSource, packedLight, packedOverlay);
        renderStack(result, 0.73D, poseStack, bufferSource, packedLight, packedOverlay);

        poseStack.popPose();
    }

    private void renderStack(ItemStack stack, double x, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (stack.isEmpty()) {
            return;
        }

        poseStack.pushPose();
        poseStack.translate(x, stack.getItem() instanceof BlockItem ? BLOCK_ITEM_SURFACE_Y : ITEM_SURFACE_Y, ITEM_SURFACE_Z);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(ITEM_SURFACE_PITCH));
        poseStack.scale(0.32F, 0.32F, 0.32F);
        itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, packedOverlay, poseStack, bufferSource, null, 0);
        poseStack.popPose();
    }
}
