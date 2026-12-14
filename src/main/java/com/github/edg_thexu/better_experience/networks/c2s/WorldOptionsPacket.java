package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.module.worldoptions.WireCodec;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import com.github.edg_thexu.better_experience.networks.NetworkHandler;
import com.github.edg_thexu.better_experience.networks.s2c.WorldOptionsSnapshotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

public record WorldOptionsPacket(int request, boolean update, int changedDelegated, WorldOptions.Values values) {
    public static final WireCodec<WorldOptionsPacket> STREAM_CODEC = new WireCodec<>((buf, packet) -> {
        buf.writeVarInt(packet.request);
        buf.writeBoolean(packet.update);
        buf.writeVarInt(packet.changedDelegated);
        WorldOptions.Values.STREAM_CODEC.encode(buf, packet.values);
    }, buf -> new WorldOptionsPacket(buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), WorldOptions.Values.STREAM_CODEC.decode(buf)));

    public static void handle(WorldOptionsPacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        context.setPacketHandled(true);
        context.enqueueWork(() -> {
            if (context.getSender() != null) handle(context.getSender(), packet);
        });
    }

    public static void handle(ServerPlayer player, WorldOptionsPacket packet) {
        var options = WorldOptions.get(player.server);
        boolean editable = player.hasPermissions(2) || player.server.isSingleplayerOwner(player.getGameProfile());
        if (packet.update && editable && options.update(packet.values.with(WorldOptions.Feature.SPAWN_ADJUSTMENTS,
            options.values().enabled(WorldOptions.Feature.SPAWN_ADJUSTMENTS)))) {
            options.applyDelegated(player, packet.values, packet.changedDelegated);
            NetworkHandler.CHANNEL.send(PacketDistributor.ALL.noArg(), new WorldOptionsSnapshotPacket(0, false, options.snapshot(player.server)));
            // 开关变化后刷新已经打开的工作台。
            for (ServerPlayer viewer : player.server.getPlayerList().getPlayers()) {
                var menu = viewer.containerMenu;
                if (menu instanceof CraftingMenu || menu instanceof InventoryMenu) {
                    menu.slotsChanged(viewer.getInventory());
                    menu.broadcastChanges();
                }
            }
        }
        NetworkHandler.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new WorldOptionsSnapshotPacket(packet.request, editable, options.snapshot(player.server)));
    }
}
