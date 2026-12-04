package org.confluence.better_experience.networks.c2s;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.block.AutoFishBlock;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.item.ShimmerShip;
import org.confluence.better_experience.menu.PotionBagMenu;
import org.confluence.better_experience.module.antirage.AntiRageEvents;
import org.confluence.better_experience.module.faststorage.StorageManager;
import org.jetbrains.annotations.NotNull;

public record ServerBoundPacketC2S(int code) implements CustomPacketPayload {

    public static final StreamCodec<ByteBuf, ServerBoundPacketC2S> STREAM_CODEC =
        ByteBufCodecs.INT.map(ServerBoundPacketC2S::new, ServerBoundPacketC2S::code);

    public static final Type<ServerBoundPacketC2S> TYPE =
        new Type<>(ResourceLocation.fromNamespaceAndPath(Better_experience.MODID, "serverbound_packet_c2s"));

    @Override
    public @NotNull Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ServerBoundPacketC2S packet, final IPayloadContext context) {
        context.enqueueWork(() -> {
            Player player = context.player();
            if ((packet.code == 7 || packet.code == 8) && player instanceof ServerPlayer serverPlayer) {
                AntiRageEvents.answerPrompt(serverPlayer, packet.code == 7);
                return;
            }
            if (packet.code == 6 && OptionalMod.CONFLUENCE.isLoaded()) {
                ShimmerShip.open(player);
                return;
            }
            if (packet.code == 1) {
                // 自动钓鱼机器开始
                if (player.containerMenu instanceof org.confluence.better_experience.menu.AutoFishMenu menu
                    && menu.stillValid(player) && menu.getContainer() instanceof AutoFishBlock.AutoFishMachineEntity entity) {
                    entity.tryStart(player);
                }
            } else if (packet.code == 2) {
                // 自动钓鱼机器停止
                if (player.containerMenu instanceof org.confluence.better_experience.menu.AutoFishMenu menu
                    && menu.stillValid(player) && menu.getContainer() instanceof AutoFishBlock.AutoFishMachineEntity entity) {
                    entity.stop();
                }
            } else if (packet.code == 4) {
                // 一键堆叠
                StorageManager.saveAll(player);
            } else if (packet.code == 5) {
                // 改变药水收纳状态
                if (player.containerMenu instanceof PotionBagMenu menu) {
                    menu.toggleAutoCollect();
                }
            }
        });
    }
}
