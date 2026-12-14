package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.data.component.SpaceStaffSettings;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import com.github.edg_thexu.better_experience.item.ShapeSelectionStaff;
import com.github.edg_thexu.better_experience.module.spacestaff.SpacePlacementRules;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record SpaceStaffSettingsPacketC2S(int slot, SpaceStaffSettings settings) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("space_staff_settings");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, SpaceStaffSettingsPacketC2S> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.VAR_INT, SpaceStaffSettingsPacketC2S::slot,
        SpaceStaffSettings.STREAM_CODEC, SpaceStaffSettingsPacketC2S::settings, SpaceStaffSettingsPacketC2S::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        if (this.slot < 0 || this.slot > 8 || player.getInventory().selected != this.slot
            || !(player.getMainHandItem().getItem() instanceof ShapeSelectionStaff)
            || !SpacePlacementRules.supported(this.settings.state())) return;
        player.getMainHandItem().set(ModDataComponentTypes.SPACE_STAFF_SETTINGS.get(), this.settings);
        player.containerMenu.broadcastChanges();
    }
}
