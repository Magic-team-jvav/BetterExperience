package org.confluence.better_experience.init;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.data.component.*;

import java.util.function.Supplier;

public final class ModDataComponentTypes {
    public static final DeferredRegister.DataComponents TYPES = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Better_experience.MODID);

    public static final Supplier<DataComponentType<PotionBagContents>> POTION_BAG_CONTENTS = TYPES.registerComponentType("potion_bag_contents", builder ->
        builder.persistent(PotionBagContents.CODEC)
            .networkSynchronized(PotionBagContents.STREAM_CODEC));

    public static final Supplier<DataComponentType<AmmoChainSettings>> AMMO_CHAIN_SETTINGS = TYPES.registerComponentType(
        "ammo_chain_settings", builder -> builder.persistent(AmmoChainSettings.CODEC).networkSynchronized(AmmoChainSettings.STREAM_CODEC));
    public static final Supplier<DataComponentType<AmmoChainCursor>> AMMO_CHAIN_CURSOR = TYPES.registerComponentType(
        "ammo_chain_cursor", builder -> builder.persistent(AmmoChainCursor.CODEC).networkSynchronized(AmmoChainCursor.STREAM_CODEC));

    public static final Supplier<DataComponentType<StaffSelectionShape>> STAFF_SELECTION_SHAPE = TYPES.registerComponentType("staff_selection_shape", builder ->
        builder.persistent(StaffSelectionShape.CODEC).networkSynchronized(StaffSelectionShape.STREAM_CODEC));
    public static final Supplier<DataComponentType<FluidStaffSettings>> FLUID_STAFF_SETTINGS = TYPES.registerComponentType(
        "fluid_staff_settings", builder -> builder.persistent(FluidStaffSettings.CODEC)
            .networkSynchronized(FluidStaffSettings.STREAM_CODEC));
    public static final Supplier<DataComponentType<FluidStaffStorage>> FLUID_STAFF_STORAGE = TYPES.registerComponentType(
        "fluid_staff_storage", builder -> builder.persistent(FluidStaffStorage.CODEC)
            .networkSynchronized(FluidStaffStorage.STREAM_CODEC));
    public static final Supplier<DataComponentType<SpaceStaffSettings>> SPACE_STAFF_SETTINGS = TYPES.registerComponentType(
        "space_staff_settings", builder -> builder.persistent(SpaceStaffSettings.CODEC)
            .networkSynchronized(SpaceStaffSettings.STREAM_CODEC));
}
