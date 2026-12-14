package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.data.component.SpaceBezierShape;
import com.github.edg_thexu.better_experience.data.component.StaffSelectionShape;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import com.github.edg_thexu.better_experience.item.ShapeSelectionStaff;
import com.github.edg_thexu.better_experience.module.spacestaff.SpaceShape;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

// 在同一次服务端操作中锁定包围盒和实际选点组成的多边形。
public record SpaceBezierSelectionPacketC2S(int slot, SpaceBezierShape curve) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("space_bezier_selection");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, SpaceBezierSelectionPacketC2S> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.VAR_INT, SpaceBezierSelectionPacketC2S::slot,
        SpaceBezierShape.STREAM_CODEC, SpaceBezierSelectionPacketC2S::curve, SpaceBezierSelectionPacketC2S::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        if (this.slot < 0 || this.slot > 8 || player.getInventory().selected != this.slot
            || !(player.getMainHandItem().getItem() instanceof ShapeSelectionStaff)) return;
        var stack = player.getMainHandItem();
        var settings = stack.get(ModDataComponentTypes.SPACE_STAFF_SETTINGS.get());
        if (settings == null || settings.shape() != SpaceShape.BEZIER) return;
        stack.set(ModDataComponentTypes.STAFF_SELECTION_SHAPE.get(), new StaffSelectionShape(this.curve.span()));
        stack.set(ModDataComponentTypes.SPACE_STAFF_SETTINGS.get(), settings.withCurve(this.curve));
        player.containerMenu.broadcastChanges();
    }
}
