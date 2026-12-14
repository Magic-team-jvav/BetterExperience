package com.github.edg_thexu.better_experience.networks.s2c;

import com.github.edg_thexu.better_experience.client.gui.WorldOptionsScreen;
import com.github.edg_thexu.better_experience.module.worldoptions.WireCodec;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record WorldOptionsSnapshotPacket(int request, boolean editable, WorldOptions.Values values) {
    public static final WireCodec<WorldOptionsSnapshotPacket> STREAM_CODEC = new WireCodec<>((buf, packet) -> {
        buf.writeVarInt(packet.request);
        buf.writeBoolean(packet.editable);
        WorldOptions.Values.STREAM_CODEC.encode(buf, packet.values);
    }, buf -> new WorldOptionsSnapshotPacket(buf.readVarInt(), buf.readBoolean(), WorldOptions.Values.STREAM_CODEC.decode(buf)));

    public static void handle(WorldOptionsSnapshotPacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            WorldOptions.acceptClientValues(packet.values());
            WorldOptionsScreen.receive(packet);
        });
    }
}
