package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.data.component.FluidStaffSettings;
import com.github.edg_thexu.better_experience.data.component.FluidStaffStorage;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import com.github.edg_thexu.better_experience.item.FluidStaff;
import com.github.edg_thexu.better_experience.module.fluidstaff.FluidCatalog;
import org.mesdag.portlib.network.IPortPacket;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

public record FluidStaffSettingsPacketC2S(int slot, FluidStaffSettings settings) implements IPortPacket.C2S {
    public static final net.minecraft.resources.ResourceLocation ID = Better_experience.space("fluid_staff_settings");
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, FluidStaffSettingsPacketC2S> STREAM_CODEC = PortStreamCodec.composite(
        PortByteBufCodecs.VAR_INT, FluidStaffSettingsPacketC2S::slot,
        FluidStaffSettings.STREAM_CODEC, FluidStaffSettingsPacketC2S::settings, FluidStaffSettingsPacketC2S::new);

    @Override
    public net.minecraft.resources.ResourceLocation identifier() {
        return ID;
    }

    @Override
    public void work(net.minecraft.server.level.ServerPlayer player) {
        var stack = player.getMainHandItem();
        if (player.isSpectator() || this.slot < 0 || this.slot > 8 || player.getInventory().selected != this.slot
            || !(stack.getItem() instanceof FluidStaff)) return;
        var fluid = this.settings.fluid();
        var storage = stack.getOrDefault(ModDataComponentTypes.FLUID_STAFF_STORAGE.get(), FluidStaffStorage.EMPTY);
        // 组件补丁不能凭空构造储罐中未保存的流体变体。
        var previous = stack.getOrDefault(ModDataComponentTypes.FLUID_STAFF_SETTINGS.get(), FluidStaffSettings.defaults());
        if (!FluidCatalog.isSource(fluid.getFluid()) || (fluid.hasTag() && storage.amount(fluid) == 0
            && !fluid.isFluidEqual(previous.fluid())))
            return;
        stack.set(ModDataComponentTypes.FLUID_STAFF_SETTINGS.get(), this.settings);
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }
}
