package com.github.edg_thexu.better_experience.client.renderer;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.block.AutoFishBlock;
import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.ForgeHooksClient;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedBlockGeoModel;
import software.bernie.geckolib.renderer.GeoBlockRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

public class AutoFishBlockRenderer implements net.minecraft.client.renderer.blockentity.BlockEntityRenderer<AutoFishBlock.AutoFishMachineEntity> {
    public static final ModelResourceLocation CAST_ROD_MODEL = new ModelResourceLocation(ResourceLocation.withDefaultNamespace("fishing_rod_cast"), "inventory");
    private static final float VANILLA_PLAYER_SCALE = 0.9375f;
    private final PlayerModel<AbstractClientPlayer> playerModel;
    private final PlayerModel<AbstractClientPlayer> slimPlayerModel;
    private final @Nullable ConfluenceBobberRenderer confluenceBobber =
        OptionalMod.CONFLUENCE.isLoaded() ? new ConfluenceBobberRenderer() : null;

    private final GlowRenderer glow = new GlowRenderer();

    private static final class GlowRenderer extends GeoBlockRenderer<AutoFishBlock.AutoFishMachineEntity> {
        GlowRenderer() {
            super(new DefaultedBlockGeoModel<>(Better_experience.space("auto_fish_block")));
            this.addRenderLayer(new AutoGlowingGeoLayer<>(this) {
                @Override
                public void render(PoseStack poseStack, AutoFishBlock.AutoFishMachineEntity animatable, BakedGeoModel bakedModel, @Nullable RenderType renderType, MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {

                    super.render(poseStack, animatable, bakedModel, renderType, bufferSource, buffer, partialTick, packedLight, packedOverlay);
                }

                @Override
                protected ResourceLocation getTextureResource(AutoFishBlock.AutoFishMachineEntity animatable) {
                    return Better_experience.space("textures/block/auto_fish_block_glow.png");
                }

            });
        }

        public void actuallyRender(PoseStack poseStack, AutoFishBlock.AutoFishMachineEntity animatable, BakedGeoModel model, @Nullable RenderType renderType,
                                   MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, boolean isReRender, float partialTick,
                                   int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {

            if (isReRender)
                super.actuallyRender(poseStack, animatable, model, renderType, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        }

        public void reRender(BakedGeoModel model, PoseStack poseStack, MultiBufferSource bufferSource, AutoFishBlock.AutoFishMachineEntity animatable,
                             RenderType renderType, VertexConsumer buffer, float partialTick,
                             int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {

            if (animatable.fishingCycle() == null) return;
            poseStack.scale(1.1f, 1.1f, 1.1f);
            super.reRender(model, poseStack, bufferSource, animatable, renderType, buffer, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
        }


    }

    public AutoFishBlockRenderer() {

        var models = Minecraft.getInstance().getEntityModels();
        playerModel = new PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER), false);
        slimPlayerModel = new PlayerModel<>(models.bakeLayer(ModelLayers.PLAYER_SLIM), true);
    }

    @Override
    public AABB getRenderBoundingBox(AutoFishBlock.AutoFishMachineEntity blockEntity) {
        return blockEntity.getRenderBoundingBox().inflate(3, 2, 3);
    }

    private static final RenderType RENDER_TYPE = RenderType.entityCutout(ResourceLocation.withDefaultNamespace("textures/entity/fishing_hook.png"));

    @Override
    public void render(AutoFishBlock.AutoFishMachineEntity entity, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight, int packedOverlay) {
        glow.render(entity, partialTick, poseStack, buffer, packedLight, packedOverlay);
        var viewer = Minecraft.getInstance().player;
        var cycle = entity.fishingCycle();
        var level = entity.getLevel();
        if (cycle == null || viewer == null || level == null) return;
        var fishingRod = cycle.rod();

        float elapsed = cycle.elapsed(level.getGameTime(), partialTick);
        float remaining = cycle.duration() - elapsed;
        float turn = Mth.clamp(elapsed / 8f, 0f, 1f);
        float yaw = Mth.rotLerp(turn * turn * (3f - 2f * turn), cycle.startingYaw(), cycle.landingYaw(entity.getBlockPos()));
        double radians = Math.toRadians(yaw);
        Vec3 forward = new Vec3(-Math.sin(radians), 0, -Math.cos(radians));
        Vec3 right = new Vec3(-forward.z, 0, forward.x);
        float cast = Mth.clamp(elapsed / 12f, 0f, 1f);
        float reel = 1f - Mth.clamp(remaining / 12f, 0f, 1f);
        var model = "slim".equals(viewer.getModelName()) ? slimPlayerModel : playerModel;
        HumanoidArm arm = viewer.getMainArm();
        model.young = false;
        model.rightArmPose = arm == HumanoidArm.RIGHT ? HumanoidModel.ArmPose.ITEM : HumanoidModel.ArmPose.EMPTY;
        model.leftArmPose = arm == HumanoidArm.LEFT ? HumanoidModel.ArmPose.ITEM : HumanoidModel.ArmPose.EMPTY;
        model.attackTime = cast < 1f ? cast : reel < 1f ? reel : 0f;
        model.setupAnim(viewer, 0, 0, level.getGameTime() % 24000 + partialTick, 0, 0);
        PoseStack playerPose = new PoseStack();
        playerPose.translate(0.5 - forward.x * 0.15, 1.02, 0.5 - forward.z * 0.15);
        playerPose.mulPose(Axis.YP.rotationDegrees(yaw));
        playerPose.scale(-VANILLA_PLAYER_SCALE, -VANILLA_PLAYER_SCALE, VANILLA_PLAYER_SCALE);
        playerPose.translate(0, -1.501, 0);

        boolean leftHand = arm == HumanoidArm.LEFT;
        var display = leftHand ? ItemDisplayContext.THIRD_PERSON_LEFT_HAND : ItemDisplayContext.THIRD_PERSON_RIGHT_HAND;
        playerPose.pushPose();
        // 原版 ItemInHandLayer 的手部变换，竿尖与物品模型共享坐标。
        model.translateToHand(arm, playerPose);
        playerPose.mulPose(Axis.XP.rotationDegrees(-90));
        playerPose.mulPose(Axis.YP.rotationDegrees(180));
        playerPose.translate((leftHand ? -1 : 1) / 16f, 0.125f, -0.625f);
        var minecraft = Minecraft.getInstance();
        var itemRenderer = minecraft.getItemRenderer();
        var rodModel = fishingRod.is(Items.FISHING_ROD) ? minecraft.getModelManager().getModel(CAST_ROD_MODEL) : itemRenderer.getModel(fishingRod, entity.getLevel(), null, 0);
        poseStack.pushPose();
        poseStack.mulPoseMatrix(playerPose.last().pose());
        itemRenderer.render(fishingRod, display, leftHand, poseStack, buffer, packedLight, OverlayTexture.NO_OVERLAY, rodModel);
        poseStack.popPose();
        ForgeHooksClient.handleCameraTransforms(playerPose, rodModel, display, leftHand);
        float tipOffset = 6.5f / 16f;
        Vector3f rodEnd = playerPose.last().pose().transformPosition(new Vector3f(tipOffset, tipOffset, 0));
        playerPose.popPose();
        Vec3 tip = new Vec3(rodEnd.x, rodEnd.y, rodEnd.z);
        Vec3 floatAt = cycle.landing().subtract(Vec3.atLowerCornerOf(entity.getBlockPos()))
            .add(0, Mth.sin(elapsed * 0.2f) * 0.018, 0);
        double travel = Math.min(cast, 1f - reel);
        double fall = reel == 0 ? travel * travel : travel;
        double arcHeight = 0.12 + 0.08 * floatAt.subtract(tip).horizontalDistance();
        Vec3 bobber = new Vec3(Mth.lerp(travel, tip.x, floatAt.x),
            Mth.lerp(fall, tip.y, floatAt.y) + arcHeight * Math.sin(Math.PI * travel) * (1 - reel),
            Mth.lerp(travel, tip.z, floatAt.z));
        Vec3 toBobber = bobber.subtract(new Vec3(0.5 - forward.x * 0.15, 2.64, 0.5 - forward.z * 0.15));
        model.head.xRot = (float) Mth.clamp(Math.atan2(-toBobber.y, toBobber.horizontalDistance()), 0, Math.toRadians(70));
        model.head.yRot = (float) Mth.clamp(Math.atan2(toBobber.dot(right), toBobber.dot(forward)),
            Math.toRadians(-60), Math.toRadians(60));
        model.hat.copyFrom(model.head);
        poseStack.pushPose();
        poseStack.mulPoseMatrix(playerPose.last().pose());
        model.renderToBuffer(poseStack, buffer.getBuffer(RenderType.entityCutoutNoCull(viewer.getSkinTextureLocation())),
            packedLight, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        poseStack.popPose();

        boolean customBobber = confluenceBobber != null && cycle.bobberVariant() >= 0;
        renderLine(buffer.getBuffer(RenderType.lineStrip()), poseStack.last(), tip, bobber.add(0, customBobber ? 0.25 : 0.18, 0));
        poseStack.pushPose();
        poseStack.translate(bobber.x, bobber.y, bobber.z);
        if (customBobber) {
            confluenceBobber.render(level, cycle.bobberVariant(), partialTick, poseStack, buffer, packedLight);
        } else {
            renderVanillaBobber(poseStack, buffer, packedLight);
        }
        poseStack.popPose();
    }

    private static void renderVanillaBobber(PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        PoseStack.Pose posestack$pose = poseStack.last();
        VertexConsumer vertexconsumer = buffer.getBuffer(RENDER_TYPE);
        vertex(vertexconsumer, posestack$pose, packedLight, 0.0F, 0, 0, 1);
        vertex(vertexconsumer, posestack$pose, packedLight, 1.0F, 0, 1, 1);
        vertex(vertexconsumer, posestack$pose, packedLight, 1.0F, 1, 1, 0);
        vertex(vertexconsumer, posestack$pose, packedLight, 0.0F, 1, 0, 0);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int packedLight, float x, int y, int u, int v) {
        consumer.vertex(pose.pose(), x - 0.5F, (float) y - 0.5F, 0.0F).color(-1).uv((float) u, (float) v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(packedLight).normal(pose.normal(), 0.0F, 1.0F, 0.0F).endVertex();
    }

    private static void renderLine(VertexConsumer consumer, PoseStack.Pose pose, Vec3 tip, Vec3 bobber) {
        Vec3 delta = tip.subtract(bobber);
        for (int i = 0; i <= 16; i++) {
            double t = i / 16.0;
            // 原版 FishingHookRenderer 的二次曲线，从浮漂连到竿尖。
            Vec3 point = bobber.add(delta.x * t, delta.y * (t * t + t) * 0.5, delta.z * t);
            Vec3 tangent = new Vec3(delta.x, delta.y * (t + 0.5), delta.z).normalize();
            consumer.vertex(pose.pose(), (float) point.x, (float) point.y, (float) point.z).color(0xFF000000)
                .normal(pose.normal(), (float) tangent.x, (float) tangent.y, (float) tangent.z).endVertex();
        }
    }

}
