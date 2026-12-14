package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.data.component.AmmoChainCursor;
import com.github.edg_thexu.better_experience.data.component.AmmoChainSettings;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import com.github.edg_thexu.better_experience.menu.AmmoChainMenu;
import com.github.edg_thexu.better_experience.module.ammochain.AmmoChainManager;
import net.minecraft.world.item.ItemStack;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record AmmoChainSettingsPacketC2S(int containerId, AmmoChainSettings settings) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("ammo_chain_settings");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, AmmoChainSettingsPacketC2S> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.VAR_INT, AmmoChainSettingsPacketC2S::containerId, AmmoChainSettings.STREAM_CODEC,
        AmmoChainSettingsPacketC2S::settings, AmmoChainSettingsPacketC2S::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        if (player.isSpectator() || !(player.containerMenu instanceof AmmoChainMenu menu)
            || menu.containerId != this.containerId || !menu.stillValid(player)) return;
        var stack = menu.source();
        var previous = menu.settings();
        for (var entry : this.settings.entries()) {
            if (entry.isEmpty()) continue;
            var ammo = entry.ammo();
            if (!AmmoChainManager.isAmmo(ammo) || !ammo.isItemEnabled(player.level().enabledFeatures())) return;
            if (AmmoChainManager.isCatalogAmmo(ammo, player.level().enabledFeatures())) continue;
            boolean owned = AmmoChainManager.hasAmmo(player, ammo);
            boolean retained = previous.entries().stream().anyMatch(item -> ItemStack.isSameItemSameTags(item.ammo(), ammo));
            if (!owned && !retained) return;
        }
        stack.set(ModDataComponentTypes.AMMO_CHAIN_SETTINGS.get(), this.settings);
        stack.set(ModDataComponentTypes.AMMO_CHAIN_CURSOR.get(), AmmoChainCursor.DEFAULT);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }
}
