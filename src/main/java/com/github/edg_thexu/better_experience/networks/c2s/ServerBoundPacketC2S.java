package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.github.edg_thexu.better_experience.item.ShimmerShip;
import com.github.edg_thexu.better_experience.module.antirage.AntiRageEvents;
import com.github.edg_thexu.better_experience.module.faststorage.StorageManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ServerBoundPacketC2S {

    int code;

    public ServerBoundPacketC2S(int code) {
        this.code = code;
    }

    public ServerBoundPacketC2S(FriendlyByteBuf buf) {
        this.code = buf.readInt();
    }

    public static ServerBoundPacketC2S decode(FriendlyByteBuf buffer) {
        return new ServerBoundPacketC2S(buffer);
    }

    public static void encode(ServerBoundPacketC2S packet, FriendlyByteBuf buf) {
        buf.writeInt(packet.code);
    }
    
    public static void handle(ServerBoundPacketC2S packet, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            var player = context.getSender();
            if (player == null) return;
            if (packet.code == 6 && OptionalMod.CONFLUENCE.isLoaded()) {
                ShimmerShip.open(player);
            } else if (packet.code == 4) {
                // 一键堆叠
                StorageManager.saveAll(player);
            } else if (packet.code == 7 || packet.code == 8) {
                AntiRageEvents.answerPrompt(player, packet.code == 7);
            }
        });
        context.setPacketHandled(true);
    }
}
