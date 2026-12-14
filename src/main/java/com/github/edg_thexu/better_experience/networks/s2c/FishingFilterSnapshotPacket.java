package com.github.edg_thexu.better_experience.networks.s2c;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.client.gui.container.AutoFishScreen;
import com.github.edg_thexu.better_experience.module.autofish.FishingCatchFilter;
import net.minecraft.network.FriendlyByteBuf;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record FishingFilterSnapshotPacket(int containerId, int revision, FishingCatchFilter filter,
                                          Result result) implements IPortPacket.S2C {
    public enum Result {OPEN, SAVED, CHANGED}

    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("fishing_filter_snapshot");
    public static final PortStreamCodec<FriendlyByteBuf, FishingFilterSnapshotPacket> STREAM_CODEC = PortStreamCodec.ofMember((packet, buf) -> {
        buf.writeVarInt(packet.containerId());
        buf.writeVarInt(packet.revision());
        FishingCatchFilter.STREAM_CODEC.encode(buf, packet.filter());
        buf.writeEnum(packet.result());
    }, buf -> new FishingFilterSnapshotPacket(buf.readVarInt(), buf.readVarInt(),
        FishingCatchFilter.STREAM_CODEC.decode(buf), buf.readEnum(Result.class)));

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.world.entity.player.Player sender) {
        AutoFishScreen.receiveFilter(this);
    }
}
