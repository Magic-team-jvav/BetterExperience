package org.confluence.better_experience.data.gen.tag;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.module.ammochain.AmmoChainManager;
import org.confluence.better_experience.module.autofish.FishingCatchFilter;
import org.confluence.mod.common.init.item.AccessoryItems;
import org.confluence.terra_curio.common.init.TCItems;
import org.jetbrains.annotations.Nullable;

import java.util.concurrent.CompletableFuture;

public final class ModItemTagsProvider extends ItemTagsProvider {
    public static final TagKey<Item> ANGLER_REWARDS =
        TagKey.create(Registries.ITEM, Better_experience.space("angler_rewards"));

    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                               CompletableFuture<TagLookup<Block>> blockTags, @Nullable ExistingFileHelper helper) {
        super(output, lookup, blockTags, Better_experience.MODID, helper);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        tag(AmmoChainManager.AMMO).addTag(ItemTags.ARROWS).add(Items.FIREWORK_ROCKET);
        tag(FishingCatchFilter.JUNK)
            .add(
                Items.LILY_PAD, Items.BOWL, Items.LEATHER, Items.LEATHER_BOOTS,
                Items.ROTTEN_FLESH, Items.STICK, Items.STRING, Items.POTION, Items.BONE,
                Items.INK_SAC, Items.TRIPWIRE_HOOK, Items.BAMBOO);
        tag(ANGLER_REWARDS)
            .addOptional(AccessoryItems.HIGH_TEST_FISHING_LINE.getId())
            .addOptional(AccessoryItems.TACKLE_BOX.getId())
            .addOptional(TCItems.ANGLER_EARRING.getId())
            .addOptional(TCItems.FISHERMANS_POCKET_GUIDE.getId())
            .addOptional(TCItems.WEATHER_RADIO.getId())
            .addOptional(TCItems.SEXTANT.getId());
    }
}
