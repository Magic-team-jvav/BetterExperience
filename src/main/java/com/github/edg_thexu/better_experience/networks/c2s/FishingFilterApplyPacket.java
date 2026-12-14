package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.menu.AutoFishMenu;
import com.github.edg_thexu.better_experience.module.autofish.FishingCatchFilter;
import net.minecraft.network.FriendlyByteBuf;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record FishingFilterApplyPacket(int containerId, int revision,
                                       FishingCatchFilter filter) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("fishing_filter_apply");
    public static final PortStreamCodec<FriendlyByteBuf, FishingFilterApplyPacket> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.VAR_INT, FishingFilterApplyPacket::containerId,
        PortByteBufCodecs.VAR_INT, FishingFilterApplyPacket::revision,
        FishingCatchFilter.STREAM_CODEC, FishingFilterApplyPacket::filter, FishingFilterApplyPacket::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        if (player.containerMenu instanceof AutoFishMenu menu
            && menu.containerId == this.containerId()) {
            menu.applyFilter(player, this.revision(), this.filter());
        }
    }
}
