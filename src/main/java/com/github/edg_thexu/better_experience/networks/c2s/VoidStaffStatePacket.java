package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.module.voidstaff.VoidStaffManager;
import com.github.edg_thexu.better_experience.networks.ModStreamCodecs;
import net.minecraft.world.level.block.state.BlockState;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.UUID;

public record VoidStaffStatePacket(int slot, UUID token, BlockState state) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("void_staff_state");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, VoidStaffStatePacket> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.VAR_INT, VoidStaffStatePacket::slot, PortByteBufCodecs.UUID, VoidStaffStatePacket::token,
        ModStreamCodecs.BLOCK_STATE, VoidStaffStatePacket::state, VoidStaffStatePacket::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        VoidStaffManager.changeState(player, this.slot, this.token, this.state);
    }
}
