package org.confluence.better_experience.networks.c2s;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.module.spawning.SpawnController;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.confluence.better_experience.networks.s2c.WorldOptionsSnapshotPacket;

public record WorldOptionsPacket(int request, boolean update, int changedDelegated,
                                 WorldOptions.Values values) implements CustomPacketPayload {
    public static final Type<WorldOptionsPacket> TYPE = new Type<>(Better_experience.space("world_options"));
    public static final StreamCodec<FriendlyByteBuf, WorldOptionsPacket> STREAM_CODEC = StreamCodec.of((buf, packet) -> {
        buf.writeVarInt(packet.request);
        buf.writeBoolean(packet.update);
        buf.writeVarInt(packet.changedDelegated);
        WorldOptions.Values.STREAM_CODEC.encode(buf, packet.values);
    }, buf -> new WorldOptionsPacket(buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), WorldOptions.Values.STREAM_CODEC.decode(buf)));

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(WorldOptionsPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) handle(player, packet);
        });
    }

    public static void handle(ServerPlayer player, WorldOptionsPacket packet) {
        var options = WorldOptions.get(player.server);
        boolean editable = SpawnController.canEdit(player);
        if (packet.update && editable && options.update(packet.values.with(WorldOptions.Feature.SPAWN_ADJUSTMENTS,
            options.values().enabled(WorldOptions.Feature.SPAWN_ADJUSTMENTS)))) {
            options.applyDelegated(player, packet.values, packet.changedDelegated);
            PacketDistributor.sendToAllPlayers(new WorldOptionsSnapshotPacket(0, false, options.snapshot(player.server)));
            // 开关变化后刷新已经打开的工作台。
            for (ServerPlayer viewer : player.server.getPlayerList().getPlayers()) {
                var menu = viewer.containerMenu;
                if (menu instanceof net.minecraft.world.inventory.CraftingMenu || menu instanceof net.minecraft.world.inventory.InventoryMenu) {
                    menu.slotsChanged(viewer.getInventory());
                    menu.broadcastChanges();
                }
            }
        }
        PacketDistributor.sendToPlayer(player, new WorldOptionsSnapshotPacket(packet.request, editable, options.snapshot(player.server)));
    }
}
