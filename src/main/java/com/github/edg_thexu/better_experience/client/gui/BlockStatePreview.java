package com.github.edg_thexu.better_experience.client.gui;

import com.github.edg_thexu.better_experience.Better_experience;
import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

// 直接渲染选中的方块状态，包括朝向和台阶、楼梯形状。
public final class BlockStatePreview {
    private BlockState cachedState;
    private BlockEntity entity;
    private boolean failed;

    public void render(GuiGraphics graphics, BlockState state, int x, int y, int size) {
        Minecraft minecraft = Minecraft.getInstance();
        boolean changed = cachedState != state;
        if (changed) {
            cachedState = state;
            entity = null;
            failed = false;
        }
        graphics.fill(x, y, x + size, y + size, 0xDC18212B);
        graphics.renderOutline(x, y, size, size, 0xFF78CCE6);
        if (failed) {
            graphics.drawCenteredString(minecraft.font, "?", x + size / 2, y + size / 2 - 4, 0xFFFFFF);
            return;
        }
        graphics.flush();
        graphics.enableScissor(x + 1, y + 1, x + size - 1, y + size - 1);
        var pose = graphics.pose();
        pose.pushPose();
        try {
            pose.mulPoseMatrix(SpacePreviewTransform.model(x, y, size));
            Lighting.setupFor3DItems();
            RenderSystem.enableDepthTest();
            if (changed && state.getRenderShape() == RenderShape.ENTITYBLOCK_ANIMATED
                && state.getBlock() instanceof EntityBlock block) {
                entity = block.newBlockEntity(BlockPos.ZERO, state);
            }
            if (entity != null) {
                // 预览不加入世界或执行刻更新，世界引用仅供渲染器读取朝向。
                // 木桶等方块实体要求世界引用非空，因此只设置一次。
                if (entity.getLevel() != minecraft.level) entity.setLevel(minecraft.level);
                minecraft.getBlockEntityRenderDispatcher().renderItem(entity, pose, graphics.bufferSource(),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            } else {
                minecraft.getBlockRenderer().renderSingleBlock(state, pose, graphics.bufferSource(),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
            }
        } catch (RuntimeException exception) {
            // 第三方模型渲染异常时跳过该模型，仍保留编辑界面。
            failed = true;
            Better_experience.LOGGER.warn("Cannot preview block state {}", state, exception);
        } finally {
            try {
                // GuiGraphics.flush 会关闭深度测试，绘制三维模型前需要恢复。
                graphics.bufferSource().endBatch();
            } finally {
                pose.popPose();
                graphics.disableScissor();
                RenderSystem.setShaderColor(1, 1, 1, 1);
                Lighting.setupFor3DItems();
                RenderSystem.enableDepthTest();
            }
        }
    }

    public void clear() {
        cachedState = null;
        entity = null;
        failed = false;
    }

    /**
     * 精妙存储木桶等方块的名称含有 %s%sBarrel 之类占位符，
     * 要通过对应物品解析，否则 Block#getName() 会直接显示占位符。
     */
    public static Component displayName(BlockState state) {
        var item = state.getBlock().asItem();
        return item == Items.AIR ? state.getBlock().getName() : new ItemStack(item).getHoverName();
    }
}
