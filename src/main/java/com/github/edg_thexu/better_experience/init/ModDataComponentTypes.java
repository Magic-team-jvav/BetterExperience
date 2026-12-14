package com.github.edg_thexu.better_experience.init;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.data.component.*;
import net.minecraft.nbt.CompoundTag;
import org.mesdag.portlib.component.PortDataComponentType;
import org.mesdag.portlib.registries.PortRegisterHandler;
import org.mesdag.portlib.registries.PortRegistryEntry;

public final class ModDataComponentTypes {
    public static final PortRegistryEntry<PortDataComponentType<?>, PortDataComponentType<CompoundTag>> ITEM_CONTAINER_COMPONENT = PortRegisterHandler.dataComponent(Better_experience.MODID).builder("item_container", builder -> builder.persistent(CompoundTag.CODEC));

    public static final PortRegistryEntry<PortDataComponentType<?>, PortDataComponentType<PotionBagContents>> POTION_BAG_CONTENTS = PortRegisterHandler.dataComponent(Better_experience.MODID).builder("potion_bag_contents", builder -> builder.persistent(PotionBagContents.CODEC).networkSynchronized(PotionBagContents.STREAM_CODEC));
    public static final PortRegistryEntry<PortDataComponentType<?>, PortDataComponentType<AmmoChainSettings>> AMMO_CHAIN_SETTINGS = PortRegisterHandler.dataComponent(Better_experience.MODID).builder("ammo_chain_settings", builder -> builder.persistent(AmmoChainSettings.CODEC).networkSynchronized(AmmoChainSettings.STREAM_CODEC));
    public static final PortRegistryEntry<PortDataComponentType<?>, PortDataComponentType<AmmoChainCursor>> AMMO_CHAIN_CURSOR = PortRegisterHandler.dataComponent(Better_experience.MODID).builder("ammo_chain_cursor", builder -> builder.persistent(AmmoChainCursor.CODEC).networkSynchronized(AmmoChainCursor.STREAM_CODEC));
    public static final PortRegistryEntry<PortDataComponentType<?>, PortDataComponentType<StaffSelectionShape>> STAFF_SELECTION_SHAPE = PortRegisterHandler.dataComponent(Better_experience.MODID).builder("staff_selection_shape", builder -> builder.persistent(StaffSelectionShape.CODEC).networkSynchronized(StaffSelectionShape.STREAM_CODEC));
    public static final PortRegistryEntry<PortDataComponentType<?>, PortDataComponentType<FluidStaffSettings>> FLUID_STAFF_SETTINGS = PortRegisterHandler.dataComponent(Better_experience.MODID).builder("fluid_staff_settings", builder -> builder.persistent(FluidStaffSettings.CODEC).networkSynchronized(FluidStaffSettings.STREAM_CODEC));
    public static final PortRegistryEntry<PortDataComponentType<?>, PortDataComponentType<FluidStaffStorage>> FLUID_STAFF_STORAGE = PortRegisterHandler.dataComponent(Better_experience.MODID).builder("fluid_staff_storage", builder -> builder.persistent(FluidStaffStorage.CODEC).networkSynchronized(FluidStaffStorage.STREAM_CODEC));
    public static final PortRegistryEntry<PortDataComponentType<?>, PortDataComponentType<SpaceStaffSettings>> SPACE_STAFF_SETTINGS = PortRegisterHandler.dataComponent(Better_experience.MODID).builder("space_staff_settings", builder -> builder.persistent(SpaceStaffSettings.CODEC).networkSynchronized(SpaceStaffSettings.STREAM_CODEC));

    public static void init() {
    }
}
