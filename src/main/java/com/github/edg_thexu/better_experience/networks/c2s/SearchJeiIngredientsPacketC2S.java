package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.intergration.jei.NearbyRecipeTransfer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record SearchJeiIngredientsPacketC2S(int menuId, ResourceLocation recipeId,
                                            boolean maxTransfer) implements IPortPacket.C2S {
    public static final ResourceLocation ID = Better_experience.space("nearby_transfer");
    public static final PortStreamCodec<FriendlyByteBuf, SearchJeiIngredientsPacketC2S> STREAM_CODEC = PortStreamCodec.ofMember(
        (packet, buf) -> buf.writeVarInt(packet.menuId).writeResourceLocation(packet.recipeId).writeBoolean(packet.maxTransfer),
        buf -> new SearchJeiIngredientsPacketC2S(buf.readVarInt(), buf.readResourceLocation(), buf.readBoolean()));

    @Override
    public ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(ServerPlayer player) {
        NearbyRecipeTransfer.fill(player, menuId, recipeId, maxTransfer);
    }
}
