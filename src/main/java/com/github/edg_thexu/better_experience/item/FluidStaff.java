package com.github.edg_thexu.better_experience.item;

import com.github.edg_thexu.better_experience.module.fluidstaff.FluidStaffHandler;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.List;

public final class FluidStaff extends ShapeSelectionStaff {
    public FluidStaff(Properties properties) {
        super(properties);
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag tag) {
        return new ICapabilityProvider() {
            private final LazyOptional<IFluidHandlerItem> handler = LazyOptional.of(() -> new FluidStaffHandler(stack));

            @Override
            public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
                return ForgeCapabilities.FLUID_HANDLER_ITEM.orEmpty(capability, handler);
            }
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level context, List<Component> tooltip, TooltipFlag flag) {
        for (String line : List.of("settings", "select", "locked", "capacity")) {
            tooltip.add(Component.translatable("better_experience.fluid.tooltip." + line));
        }
    }
}
