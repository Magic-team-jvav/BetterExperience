package org.confluence.better_experience.networks.c2s;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.menu.AutoFishMenu;
import org.confluence.better_experience.module.autofish.FishingCatchFilter;

public record FishingFilterApplyPacket(int containerId, int revision,
                                       FishingCatchFilter filter) implements CustomPacketPayload {
    public static final Type<FishingFilterApplyPacket> TYPE = new Type<>(Better_experience.space("fishing_filter_apply"));
    public static final StreamCodec<FriendlyByteBuf, FishingFilterApplyPacket> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, FishingFilterApplyPacket::containerId,
        ByteBufCodecs.VAR_INT, FishingFilterApplyPacket::revision,
        FishingCatchFilter.STREAM_CODEC, FishingFilterApplyPacket::filter, FishingFilterApplyPacket::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(FishingFilterApplyPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player && player.containerMenu instanceof AutoFishMenu menu
                && menu.containerId == packet.containerId()) {
                menu.applyFilter(player, packet.revision(), packet.filter());
            }
        });
    }
}
