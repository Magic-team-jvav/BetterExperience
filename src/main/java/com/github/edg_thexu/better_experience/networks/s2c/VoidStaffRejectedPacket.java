package com.github.edg_thexu.better_experience.networks.s2c;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.client.voidstaff.VoidStaffClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.UUID;

public record VoidStaffRejectedPacket(UUID token, BlockPos pos) implements IPortPacket.S2C {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("void_staff_rejected");
    public static final PortStreamCodec<FriendlyByteBuf, VoidStaffRejectedPacket> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.UUID, VoidStaffRejectedPacket::token, PortByteBufCodecs.BLOCK_POS, VoidStaffRejectedPacket::pos, VoidStaffRejectedPacket::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.world.entity.player.Player sender) {
        VoidStaffClient.reject(this.token, this.pos);
    }
}
