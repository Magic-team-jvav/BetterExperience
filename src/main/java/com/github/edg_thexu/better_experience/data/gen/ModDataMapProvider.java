package com.github.edg_thexu.better_experience.data.gen;

import com.github.edg_thexu.better_experience.init.ModDataMaps;
import com.github.edg_thexu.better_experience.module.worldoptions.PortableBuffStations;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraftforge.common.crafting.conditions.ModLoadedCondition;
import org.mesdag.portlib.datamap.PortDataMapProvider;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class ModDataMapProvider extends PortDataMapProvider {
    public ModDataMapProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, lookup);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        builder(ModDataMaps.PET_PROTECTION).add(EntityType.WOLF.builtInRegistryHolder(), true, false).add(EntityType.AXOLOTL.builtInRegistryHolder(), false, false);
        var loaded = new ModLoadedCondition("confluence");
        var stations = builder(PortableBuffStations.EFFECTS);
        stations.add(id("sharpening_station"), List.of(id("sharpened")), false, loaded);
        stations.add(id("ammo_box"), List.of(id("ammo_box")), false, loaded);
        stations.add(id("bewitching_table"), List.of(id("bewitched")), false, loaded);
        var stages = builder(ModDataMaps.BOSS_BAG_STAGE);
        for (String boss : List.of("wall_of_flesh", "hill_of_flesh", "queen_slime", "the_twins", "skeletron_prime", "the_destroyer")) {
            stages.add(id(boss + "_treasure_bag"), 1, false, loaded);
        }
        stages.add(id("plantera_treasure_bag"), 2, false, loaded);
        stages.add(id("lunatic_cultist_treasure_bag"), 3, false, loaded);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("confluence", path);
    }
}
