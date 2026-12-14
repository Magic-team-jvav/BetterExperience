package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.data.component.StaffSelectionShape;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import com.github.edg_thexu.better_experience.item.SelectionStaff;
import net.minecraft.network.FriendlyByteBuf;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.Optional;

public record StaffSelectionPacketC2S(int slot, Optional<StaffSelectionShape> shape) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("staff_selection");
    public static final PortStreamCodec<FriendlyByteBuf, StaffSelectionPacketC2S> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.VAR_INT, StaffSelectionPacketC2S::slot,
        PortByteBufCodecs.optional(StaffSelectionShape.STREAM_CODEC), StaffSelectionPacketC2S::shape,
        StaffSelectionPacketC2S::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        if (this.slot < 0 || this.slot > 8 || player.getInventory().selected != this.slot) return;
        var stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof SelectionStaff staff)) return;
        if (this.shape.isPresent()) {
            StaffSelectionShape shape = this.shape.get();
            if (!shape.fits(staff.maxRange * 2 + 1)) return;
            stack.set(ModDataComponentTypes.STAFF_SELECTION_SHAPE.get(), shape);
        } else stack.remove(ModDataComponentTypes.STAFF_SELECTION_SHAPE.get());
        player.containerMenu.broadcastChanges();
    }
}
