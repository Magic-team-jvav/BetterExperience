package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import com.github.edg_thexu.better_experience.item.FluidStaff;
import com.github.edg_thexu.better_experience.module.boomstaff.StaffAimRange;
import com.github.edg_thexu.better_experience.module.fluidstaff.FluidStaffManager;
import com.github.edg_thexu.better_experience.module.spacestaff.SpaceGeometry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record FluidStaffActionPacketC2S(Vec3 center, int slot) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("fluid_staff_use");
    public static final PortStreamCodec<FriendlyByteBuf, FluidStaffActionPacketC2S> STREAM_CODEC = PortStreamCodec.ofMember(
        (packet, buffer) -> {
            buffer.writeDouble(packet.center.x).writeDouble(packet.center.y).writeDouble(packet.center.z);
            buffer.writeVarInt(packet.slot);
        },
        buffer -> new FluidStaffActionPacketC2S(new Vec3(buffer.readDouble(), buffer.readDouble(), buffer.readDouble()), buffer.readVarInt()));

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        if (!player.mayBuild() || player.isSpectator()
            || this.slot < 0 || this.slot > 8 || player.getInventory().selected != this.slot
            || !(player.getMainHandItem().getItem() instanceof FluidStaff staff)
            || player.getCooldowns().isOnCooldown(staff)) return;
        Vec3 center = this.center;
        if (!Double.isFinite(center.x) || !Double.isFinite(center.y) || !Double.isFinite(center.z)
            || !StaffAimRange.of(Double.NaN, staff.maxRange * 2).withinMaximumReach(player.getEyePosition(), center, 1))
            return;
        var stack = player.getMainHandItem();
        var selection = stack.get(ModDataComponentTypes.STAFF_SELECTION_SHAPE.get());
        var settings = stack.get(ModDataComponentTypes.SPACE_STAFF_SETTINGS.get());
        if (selection == null || settings == null || !selection.fits(staff.maxRange * 2 + 1)) return;
        var positions = SpaceGeometry.positions(selection.centeredAt(center), selection, settings);
        if (FluidStaffManager.getInstance().enqueue(player, positions))
            player.getCooldowns().addCooldown(staff, 20);
    }
}
