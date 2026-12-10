package org.confluence.better_experience.networks.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.gui.container.AutoFishScreen;
import org.confluence.better_experience.module.autofish.FishingCatchFilter;

public record FishingFilterSnapshotPacket(int containerId, int revision, FishingCatchFilter filter,
                                          Result result) implements CustomPacketPayload {
    public enum Result {OPEN, SAVED, CHANGED}

    public static final Type<FishingFilterSnapshotPacket> TYPE = new Type<>(Better_experience.space("fishing_filter_snapshot"));
    public static final StreamCodec<FriendlyByteBuf, FishingFilterSnapshotPacket> STREAM_CODEC = StreamCodec.of((buf, packet) -> {
        buf.writeVarInt(packet.containerId());
        buf.writeVarInt(packet.revision());
        FishingCatchFilter.STREAM_CODEC.encode(buf, packet.filter());
        buf.writeEnum(packet.result());
    }, buf -> new FishingFilterSnapshotPacket(buf.readVarInt(), buf.readVarInt(),
        FishingCatchFilter.STREAM_CODEC.decode(buf), buf.readEnum(Result.class)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FishingFilterSnapshotPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> AutoFishScreen.receiveFilter(packet));
    }
}
