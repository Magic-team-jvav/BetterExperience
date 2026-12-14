package com.github.edg_thexu.better_experience.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.level.Level;
import org.confluence.mod.common.entity.fishing.CurioFishingHook;
import org.confluence.mod.common.init.entity.ModEntities;

final class ConfluenceBobberRenderer {
    private CurioFishingHook modelEntity;

    void render(Level level, int variant, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int light) {
        if (modelEntity == null || modelEntity.level() != level) {
            modelEntity = new CurioFishingHook(ModEntities.CURIO_FISHING_HOOK.get(), level);
        }
        modelEntity.setVariant(CurioFishingHook.Variant.byId(variant));
        Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(modelEntity).render(modelEntity, 0, partialTick, poseStack, buffer, light);
    }
}
