package com.github.edg_thexu.better_experience.networks.s2c;

import com.github.edg_thexu.better_experience.client.gui.AntiRagePrompt;
import com.github.edg_thexu.better_experience.networks.NetworkHandler;

public record AntiRageSnapshotPacket(boolean enabled, boolean editable, boolean keepInventoryPrompt) {
    public static void register(int id) {
        NetworkHandler.CHANNEL.registerMessage(id, AntiRageSnapshotPacket.class,
            (p, buf) -> buf.writeBoolean(p.enabled).writeBoolean(p.editable).writeBoolean(p.keepInventoryPrompt),
            buf -> new AntiRageSnapshotPacket(buf.readBoolean(), buf.readBoolean(), buf.readBoolean()),
            (p, supplier) -> {
                supplier.get().enqueueWork(() -> AntiRagePrompt.receive(p));
                supplier.get().setPacketHandled(true);
            }, java.util.Optional.of(net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT));
    }
}
