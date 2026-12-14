package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.module.spawning.SpawnController;
import com.github.edg_thexu.better_experience.module.worldoptions.WireCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkEvent;

public record SpawnControlPacket(int request, int action, long token, double rate, double cap,
                                 ResourceLocation entity, boolean enabled) {
    public static final int QUERY = 0, SETTINGS = 1, TOGGLE = 2, RESET_FILTER = 3, SET_ENABLED = 4;
    public static final ResourceLocation NONE = Better_experience.space("none");
    public static final WireCodec<SpawnControlPacket> STREAM_CODEC = new WireCodec<>((buf, packet) -> {
        buf.writeVarInt(packet.request);
        buf.writeVarInt(packet.action);
        buf.writeLong(packet.token);
        buf.writeDouble(packet.rate);
        buf.writeDouble(packet.cap);
        buf.writeResourceLocation(packet.entity);
        buf.writeBoolean(packet.enabled);
    }, buf -> new SpawnControlPacket(buf.readVarInt(), buf.readVarInt(), buf.readLong(), buf.readDouble(),
        buf.readDouble(), buf.readResourceLocation(), buf.readBoolean()));

    public static void handle(SpawnControlPacket packet, java.util.function.Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            if (context.getSender() != null) SpawnController.handle(context.getSender(), packet);
        });
    }
}
