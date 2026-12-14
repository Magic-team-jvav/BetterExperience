package com.github.edg_thexu.better_experience.networks.s2c;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.client.voidstaff.VoidStaffClient;
import com.github.edg_thexu.better_experience.module.voidstaff.VoidCargo;
import net.minecraft.resources.ResourceLocation;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

import java.util.Optional;

public record VoidCargoPacket(ResourceLocation dimension, Optional<VoidCargo> cargo) implements IPortPacket.S2C {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("void_cargo");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, VoidCargoPacket> STREAM_CODEC = PortStreamCodec.composite(
        ResourceLocation.STREAM_CODEC, VoidCargoPacket::dimension,
        PortByteBufCodecs.optional(PortByteBufCodecs.fromCodecWithRegistries(VoidCargo.CODEC)), VoidCargoPacket::cargo, VoidCargoPacket::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.world.entity.player.Player sender) {
        VoidStaffClient.synchronize(this.dimension, this.cargo.orElse(null));
    }
}
