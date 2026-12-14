package com.github.edg_thexu.better_experience.data.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

// 流体标识包含组件，用于区分模组流体变体。
public record FluidStaffSettings(boolean placing, FluidStack fluid) {
    public static final Codec<FluidStaffSettings> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.BOOL.fieldOf("placing").forGetter(FluidStaffSettings::placing),
        FluidStack.CODEC.fieldOf("fluid").forGetter(FluidStaffSettings::fluid)
    ).apply(instance, FluidStaffSettings::new));
    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, FluidStaffSettings> STREAM_CODEC = PortByteBufCodecs.fromCodecWithRegistries(CODEC);

    public FluidStaffSettings {
        if (fluid.isEmpty()) throw new IllegalArgumentException("Select a nonempty fluid");
        fluid = new FluidStack(fluid, 1);
    }

    @Override
    public FluidStack fluid() {
        return fluid.copy();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FluidStaffSettings settings && placing == settings.placing
            && fluid.isFluidEqual(settings.fluid);
    }

    @Override
    public int hashCode() {
        return 31 * Boolean.hashCode(placing) + java.util.Objects.hash(fluid.getFluid(), fluid.getTag());
    }

    public static FluidStaffSettings defaults() {
        return new FluidStaffSettings(false, new FluidStack(Fluids.WATER, 1));
    }
}
