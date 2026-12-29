package com.woodsplitter.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.woodsplitter.block.ChopPiece;
import com.woodsplitter.block.ChoppingBlock;
import com.woodsplitter.block.ChoppingBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws the axe sticking out of the wood on the chopping block. */
public class ChoppingBlockRenderer implements BlockEntityRenderer<ChoppingBlockEntity> {
    private final ItemRenderer itemRenderer;

    public ChoppingBlockRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(ChoppingBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        ItemStack axe = blockEntity.getStuckAxe();
        if (axe.isEmpty()) {
            return;
        }
        // The axe is drawn upright with its handle buried in the wood and the head above it.
        double height = switch (blockEntity.getBlockState().getValue(ChoppingBlock.PIECE)) {
            case LOG -> 1.13D;
            case HALF -> 0.96D;
            case NONE -> 0.72D;
        };
        poseStack.pushPose();
        poseStack.translate(0.5D, height, 0.5D);
        // Turn the flat item so the blade faces a random-looking side and lean it in the wood.
        poseStack.mulPose(Axis.YP.rotationDegrees(35.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(22.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(-14.0F));
        poseStack.scale(0.95F, 0.95F, 0.95F);
        itemRenderer.renderStatic(axe.copyWithCount(1), ItemDisplayContext.FIXED, packedLight, packedOverlay,
                poseStack, bufferSource, blockEntity.getLevel(), 0);
        poseStack.popPose();
    }
}
