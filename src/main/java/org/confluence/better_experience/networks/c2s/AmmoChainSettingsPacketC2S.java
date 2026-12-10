package org.confluence.better_experience.networks.c2s;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.data.component.AmmoChainCursor;
import org.confluence.better_experience.data.component.AmmoChainSettings;
import org.confluence.better_experience.init.ModDataComponentTypes;
import org.confluence.better_experience.menu.AmmoChainMenu;
import org.confluence.better_experience.module.ammochain.AmmoChainManager;

public record AmmoChainSettingsPacketC2S(int containerId, AmmoChainSettings settings) implements CustomPacketPayload {
    public static final Type<AmmoChainSettingsPacketC2S> TYPE = new Type<>(Better_experience.space("ammo_chain_settings"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AmmoChainSettingsPacketC2S> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, AmmoChainSettingsPacketC2S::containerId, AmmoChainSettings.STREAM_CODEC,
        AmmoChainSettingsPacketC2S::settings, AmmoChainSettingsPacketC2S::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(AmmoChainSettingsPacketC2S packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            var player = context.player();
            if (player.isSpectator() || !(player.containerMenu instanceof AmmoChainMenu menu)
                || menu.containerId != packet.containerId || !menu.stillValid(player)) return;
            var stack = menu.source();
            var previous = menu.settings();
            for (var entry : packet.settings.entries()) {
                if (entry.isEmpty()) continue;
                var ammo = entry.ammo();
                if (!AmmoChainManager.isAmmo(ammo) || !ammo.isItemEnabled(player.level().enabledFeatures())) return;
                if (AmmoChainManager.isCatalogAmmo(ammo, player.level().enabledFeatures())) continue;
                boolean owned = AmmoChainManager.hasAmmo(player, ammo);
                boolean retained = previous.entries().stream().anyMatch(item -> ItemStack.isSameItemSameComponents(item.ammo(), ammo));
                if (!owned && !retained) return;
            }
            stack.set(ModDataComponentTypes.AMMO_CHAIN_SETTINGS.get(), packet.settings);
            stack.set(ModDataComponentTypes.AMMO_CHAIN_CURSOR.get(), AmmoChainCursor.DEFAULT);
            player.getInventory().setChanged();
            player.containerMenu.broadcastChanges();
        });
    }
}
