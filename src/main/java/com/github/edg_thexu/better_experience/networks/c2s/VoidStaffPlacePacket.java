package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.module.voidstaff.VoidStaffManager;
import com.github.edg_thexu.better_experience.networks.ModStreamCodecs;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.UUID;

public record VoidStaffPlacePacket(int slot, UUID token, BlockPos pos,
                                   BlockState state) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("void_staff_place");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, VoidStaffPlacePacket> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.VAR_INT, VoidStaffPlacePacket::slot, PortByteBufCodecs.UUID, VoidStaffPlacePacket::token,
        PortByteBufCodecs.BLOCK_POS, VoidStaffPlacePacket::pos, ModStreamCodecs.BLOCK_STATE,
        VoidStaffPlacePacket::state, VoidStaffPlacePacket::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        VoidStaffManager.place(player, this.slot, this.token, this.pos, this.state);
    }
}
