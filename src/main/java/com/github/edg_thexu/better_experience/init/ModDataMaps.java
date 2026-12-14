package com.github.edg_thexu.better_experience.init;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.module.worldoptions.PortableBuffStations;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import org.mesdag.portlib.datamap.PortDataMapType;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.registries.PortRegisterDataMapTypesEvent;

public final class ModDataMaps {
    public static final PortDataMapType<Item, Integer> BOSS_BAG_STAGE = PortDataMapType.builder(Better_experience.space("boss_bag_stage"), Registries.ITEM, Codec.intRange(0, 3)).build();
    private static final Codec<Integer> AMMO_THRESHOLD_CODEC = Codec.intRange(1, 9999);
    public static final PortDataMapType<Item, Integer> AMMO_SAVER_THRESHOLD = PortDataMapType.builder(Better_experience.space("ammo_saver_threshold"), Registries.ITEM, AMMO_THRESHOLD_CODEC).synced(AMMO_THRESHOLD_CODEC, false).build();
    private static final Codec<Integer> POTION_THRESHOLD_CODEC = Codec.intRange(0, 9999);
    public static final PortDataMapType<MobEffect, Integer> PERMANENT_POTION_THRESHOLD = PortDataMapType.builder(Better_experience.space("permanent_potion_threshold"), Registries.MOB_EFFECT, POTION_THRESHOLD_CODEC).synced(POTION_THRESHOLD_CODEC, false).build();
    public static final PortDataMapType<EntityType<?>, Boolean> PET_PROTECTION = PortDataMapType.builder(Better_experience.space("pet_protection_requires_owner"), Registries.ENTITY_TYPE, Codec.BOOL).build();

    public static void init() {
        PortEventHandler.addListener((PortRegisterDataMapTypesEvent event) -> {
            event.register(PortableBuffStations.EFFECTS);
            event.register(BOSS_BAG_STAGE);
            event.register(AMMO_SAVER_THRESHOLD);
            event.register(PERMANENT_POTION_THRESHOLD);
            event.register(PET_PROTECTION);
        });
    }

    private ModDataMaps() {
    }
}
