package org.confluence.better_experience.init;

import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.confluence.better_experience.Better_experience;

public final class ModDataMaps {
    public static final DataMapType<Item, Integer> BOSS_BAG_STAGE = DataMapType.builder(
        Better_experience.space("boss_bag_stage"), Registries.ITEM, Codec.intRange(0, 3)).build();
    private static final Codec<Integer> AMMO_THRESHOLD_CODEC = Codec.intRange(1, 9999);
    public static final DataMapType<Item, Integer> AMMO_SAVER_THRESHOLD = DataMapType.builder(
            Better_experience.space("ammo_saver_threshold"), Registries.ITEM, AMMO_THRESHOLD_CODEC)
        .synced(AMMO_THRESHOLD_CODEC, false).build();
    private static final Codec<Integer> POTION_THRESHOLD_CODEC = Codec.intRange(0, 9999);
    public static final DataMapType<MobEffect, Integer> PERMANENT_POTION_THRESHOLD = DataMapType.builder(
            Better_experience.space("permanent_potion_threshold"), Registries.MOB_EFFECT, POTION_THRESHOLD_CODEC)
        .synced(POTION_THRESHOLD_CODEC, false).build();
    public static final DataMapType<EntityType<?>, Boolean> PET_PROTECTION = DataMapType.builder(
        Better_experience.space("pet_protection_requires_owner"), Registries.ENTITY_TYPE, Codec.BOOL).build();

    private ModDataMaps() {
    }
}
