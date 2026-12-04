package org.confluence.better_experience.data.gen.loot;

import com.google.common.collect.Iterables;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.better_experience.init.ModBlocks;
import org.confluence.better_experience.intergration.OptionalMod;

import java.util.Collections;

public class ModBlockLootProvider extends BlockLootSubProvider {


    public ModBlockLootProvider(HolderLookup.Provider registries) {
        super(Collections.emptySet(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        dropSelf(ModBlocks.AUTO_FISH_BLOCK.get());
        if (OptionalMod.CONFLUENCE.isLoaded()) {
            dropSelf(ModBlocks.AUTO_SELL_BLOCK.get());
            dropSelf(ModBlocks.BOSS_EXCHANGE.get());
            dropSelf(ModBlocks.BOSS_BAG_SHOP.get());
        }

    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return Iterables.concat(
            getIterableFromRegister(ModBlocks.BLOCKS)

        );
    }

    private Iterable<Block> getIterableFromRegister(DeferredRegister<Block> register) {
        return register.getEntries().stream().map(holder -> (Block) holder.get()).filter(block -> map.containsKey(block.getLootTable())).toList();
    }
}
