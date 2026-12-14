package com.github.edg_thexu.better_experience.data.gen.tag;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.init.ModBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.data.ExistingFileHelper;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public final class ModItemTagsProvider extends ItemTagsProvider {
    public static final TagKey<Item> ANGLER_REWARDS = TagKey.create(Registries.ITEM, Better_experience.space("angler_rewards"));

    public static final TagKey<Item> DEMONITE_INGOT = TagKey.create(Registries.ITEM, Better_experience.space("demonite_ingot"));
    public static final TagKey<Item> FALLING_STAR = TagKey.create(Registries.ITEM, Better_experience.space("falling_star"));
    public static final TagKey<Item> PLATINUM_INGOT = TagKey.create(Registries.ITEM, Better_experience.space("platinum_ingot"));
    public static final TagKey<Item> LENS = TagKey.create(Registries.ITEM, Better_experience.space("lens"));
    public static final TagKey<Item> HELLSTONE_INGOT = TagKey.create(Registries.ITEM, Better_experience.space("hellstone_ingot"));
    public static final TagKey<Item> RUBY = TagKey.create(Registries.ITEM, Better_experience.space("ruby"));
    public static final TagKey<Item> JUNGLE_SPORE = TagKey.create(Registries.ITEM, Better_experience.space("jungle_spore"));
    public static final TagKey<Item> SILK = TagKey.create(Registries.ITEM, Better_experience.space("silk"));

    public ModItemTagsProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup,
                               CompletableFuture<TagLookup<Block>> blockTags, @Nullable ExistingFileHelper helper) {
        super(output, lookup, blockTags, Better_experience.MODID, helper);
    }

    public static TagKey<Item> optionalDrop(ResourceLocation id) {
        return TagKey.create(Registries.ITEM, id.withPrefix("drops/"));
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        // 未安装汇流时联动方块不注册，掉落表通过可选标签引用对应物品。
        for (var block : List.of(ModBlocks.BOSS_EXCHANGE, ModBlocks.BOSS_BAG_SHOP, ModBlocks.AUTO_SELL_BLOCK)) {
            tag(optionalDrop(block.getId())).addOptional(block.getId());
        }
        tag(TagKey.create(Registries.ITEM, Better_experience.space("pity_drops")));
        tag(TagKey.create(Registries.ITEM, Better_experience.space("pity_excluded")));
        tag(TagKey.create(Registries.ITEM, Better_experience.space("ammo"))).addTag(ItemTags.ARROWS).add(Items.FIREWORK_ROCKET);
        tag(TagKey.create(Registries.ITEM, Better_experience.space("fishing/junk")))
            .add(
                Items.LILY_PAD, Items.BOWL, Items.LEATHER, Items.LEATHER_BOOTS,
                Items.ROTTEN_FLESH, Items.STICK, Items.STRING, Items.POTION, Items.BONE,
                Items.INK_SAC, Items.TRIPWIRE_HOOK, Items.BAMBOO);
        tag(DEMONITE_INGOT).addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "demonite_ingot"));
        tag(FALLING_STAR).addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "falling_star"));
        tag(PLATINUM_INGOT).addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "platinum_ingot"));
        tag(LENS).addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "lens"));
        tag(HELLSTONE_INGOT).addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "hellstone_ingot"));
        tag(RUBY).addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "ruby"));
        tag(JUNGLE_SPORE).addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "jungle_spore"));
        tag(SILK).addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "silk"));
        tag(ANGLER_REWARDS)
            .addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "high_test_fishing_line"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("confluence", "tackle_box"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("terra_curio", "angler_earring"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("terra_curio", "fishermans_pocket_guide"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("terra_curio", "weather_radio"))
            .addOptional(ResourceLocation.fromNamespaceAndPath("terra_curio", "sextant"));
    }
}
