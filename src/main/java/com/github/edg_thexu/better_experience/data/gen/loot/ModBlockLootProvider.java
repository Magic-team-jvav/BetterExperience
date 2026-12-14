package com.github.edg_thexu.better_experience.data.gen.loot;

import com.github.edg_thexu.better_experience.data.gen.tag.ModItemTagsProvider;
import com.github.edg_thexu.better_experience.init.ModBlocks;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.TagEntry;

import java.util.Collections;
import java.util.List;

public class ModBlockLootProvider extends BlockLootSubProvider {

    public ModBlockLootProvider() {
        super(Collections.emptySet(), FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    protected void generate() {
        for (var block : List.of(ModBlocks.BOSS_EXCHANGE, ModBlocks.BOSS_BAG_SHOP, ModBlocks.AUTO_SELL_BLOCK)) {
            var drop = TagEntry.expandTag(ModItemTagsProvider.optionalDrop(block.getId()));
            add(block.get(), LootTable.lootTable().withPool(applyExplosionCondition(block.get(), LootPool.lootPool().add(drop))));
        }
        dropOther(ModBlocks.AUTO_FISH_BLOCK.get(), ModBlocks.AUTO_FISH_BLOCK_ITEM.get());
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream().map(holder -> (Block) holder.get()).filter(block -> map.containsKey(block.getLootTable())).toList();
    }
}
