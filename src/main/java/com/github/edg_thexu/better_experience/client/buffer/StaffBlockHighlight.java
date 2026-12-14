package com.github.edg_thexu.better_experience.client.buffer;

import com.github.edg_thexu.better_experience.data.component.FluidStaffSettings;
import com.github.edg_thexu.better_experience.data.component.SpaceStaffSettings;
import com.github.edg_thexu.better_experience.data.component.StaffSelectionShape;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import com.github.edg_thexu.better_experience.item.FluidStaff;
import com.github.edg_thexu.better_experience.item.MagicBoomStaff;
import com.github.edg_thexu.better_experience.item.ShapeSelectionStaff;
import com.github.edg_thexu.better_experience.module.boomstaff.StaffBlockEligibility;
import com.github.edg_thexu.better_experience.module.boomstaff.StaffMiningTools;
import com.github.edg_thexu.better_experience.module.boomstaff.StaffSelectionBounds;
import com.github.edg_thexu.better_experience.module.fluidstaff.FluidStaffRules;
import com.github.edg_thexu.better_experience.module.spacestaff.SpaceGeometry;
import com.github.edg_thexu.better_experience.module.spacestaff.SpacePlacementRules;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

// 仅在可操作方块发生变化时重建原版顶点缓冲。
final class StaffBlockHighlight {
    private final List<AABB> surfaces = new ArrayList<>();
    private VertexBuffer vertices;
    private StaffSelectionBounds cachedBounds;
    private ClientLevel cachedLevel;
    private ItemStack cachedTool = ItemStack.EMPTY;
    private Item cachedStaff;
    private SpaceStaffSettings cachedSettings;
    private FluidStaffSettings cachedFluidSettings;
    private StaffSelectionShape cachedSelection;
    private long cachedTick = Long.MIN_VALUE;

    void clear() {
        if (vertices != null) vertices.close();
        vertices = null;
        surfaces.clear();
        cachedBounds = null;
        cachedLevel = null;
        cachedTool = ItemStack.EMPTY;
        cachedStaff = null;
        cachedSettings = null;
        cachedFluidSettings = null;
        cachedSelection = null;
        cachedTick = Long.MIN_VALUE;
    }

    void render(StaffSelectionBounds bounds, Matrix4f matrix, Vec3 camera, int r, int g, int b) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        ItemStack tool = mc.player.getOffhandItem();
        var held = mc.player.getMainHandItem();
        var settings = held.getItem() instanceof ShapeSelectionStaff
            ? held.get(ModDataComponentTypes.SPACE_STAFF_SETTINGS.get()) : null;
        var fluidSettings = held.getItem() instanceof FluidStaff ? held.get(ModDataComponentTypes.FLUID_STAFF_SETTINGS.get()) : null;
        var selection = held.get(ModDataComponentTypes.STAFF_SELECTION_SHAPE.get());
        long tick = mc.level.getGameTime();
        if (cachedLevel != mc.level || !bounds.equals(cachedBounds) || tick - cachedTick >= 4
            || held.getItem() != cachedStaff
            || !ItemStack.matches(tool, cachedTool)
            || !Objects.equals(settings, cachedSettings)
            || !Objects.equals(fluidSettings, cachedFluidSettings)
            || !Objects.equals(selection, cachedSelection)) {
            cachedSettings = settings;
            cachedFluidSettings = fluidSettings;
            cachedSelection = selection;
            rebuild(bounds, held.getItem() instanceof MagicBoomStaff staff ? StaffMiningTools.forPlayer(mc.player, staff) : null);
            cachedBounds = bounds;
            cachedLevel = mc.level;
            cachedTick = tick;
            cachedTool = tool.copy();
            cachedStaff = held.getItem();
        }
        if (vertices == null) return;
        int maxSide = Math.max(bounds.max().getX() - bounds.min().getX() + 1,
            Math.max(bounds.max().getY() - bounds.min().getY() + 1,
                bounds.max().getZ() - bounds.min().getZ() + 1));
        float opacity = (float) (0.06 / Math.max(1, maxSide / 6.0));
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShaderColor(r / 255f, g / 255f, b / 255f, opacity);
        try {
            vertices.bind();
            vertices.drawWithShader(AABBBuffer.modelView(matrix, camera, bounds), RenderSystem.getProjectionMatrix(), GameRenderer.getPositionColorShader());
        } finally {
            VertexBuffer.unbind();
            RenderSystem.setShaderColor(1, 1, 1, 1);
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
            RenderSystem.disableBlend();
        }
    }

    private void rebuild(StaffSelectionBounds bounds, StaffMiningTools tools) {
        List<AABB> nextSurfaces = new ArrayList<>();
        var level = Minecraft.getInstance().level;
        Iterable<BlockPos> positions = cachedSettings != null && cachedSelection != null
            ? SpaceGeometry.positions(bounds, cachedSelection, cachedSettings)
            : BlockPos.betweenClosed(bounds.min(), bounds.max());
        for (BlockPos pos : positions) {
            if (level.isOutsideBuildHeight(pos) || !level.hasChunkAt(pos)) continue;
            var state = cachedSettings == null || cachedFluidSettings != null ? level.getBlockState(pos) : cachedSettings.state();
            if (cachedFluidSettings != null) {
                boolean eligible = cachedFluidSettings.placing()
                    ? FluidStaffRules.canPlace(level, pos, cachedFluidSettings.fluid(), Minecraft.getInstance().player)
                    : FluidStaffRules.canAbsorb(level, pos);
                if (!eligible) continue;
                nextSurfaces.add(new AABB(pos).inflate(.002));
                continue;
            } else if (cachedSettings != null) {
                if (!SpacePlacementRules.canPlace(level, pos, state)) continue;
            } else if (tools == null || tools.evaluate(level, pos, state) == StaffBlockEligibility.Result.SKIP)
                continue;
            var shape = state.getShape(level, pos);
            if (shape.isEmpty()) nextSurfaces.add(new AABB(pos).inflate(.002));
            else for (AABB box : shape.toAabbs()) nextSurfaces.add(box.move(pos).inflate(.002));
        }
        // 两次世界状态检查之间复用显卡上的未改变包围盒。
        if (bounds.equals(cachedBounds) && nextSurfaces.equals(surfaces)) return;
        surfaces.clear();
        surfaces.addAll(nextSurfaces);
        if (surfaces.isEmpty()) {
            if (vertices != null) vertices.close();
            vertices = null;
            return;
        }
        if (vertices == null) vertices = new VertexBuffer(VertexBuffer.Usage.DYNAMIC);
        var builder = Tesselator.getInstance().getBuilder();
        builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        var origin = bounds.min();
        var identity = new Matrix4f();
        for (var box : surfaces) {
            AABBBuffer.box(builder, identity, (float) (box.minX - origin.getX()), (float) (box.minY - origin.getY()),
                (float) (box.minZ - origin.getZ()), (float) (box.maxX - origin.getX()), (float) (box.maxY - origin.getY()),
                (float) (box.maxZ - origin.getZ()), 255, 255, 255, 255);
        }
        vertices.bind();
        try {
            vertices.upload(builder.end());
        } finally {
            VertexBuffer.unbind();
        }
    }
}
