package org.confluence.better_experience.module.autofish;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.terra_curio.common.item.curio.BaseCurioItem;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public record FishingCatchFilter(int discardedCategories, Set<ResourceLocation> excludedItems,
                                 Set<FishingExclusionRule> rules) {
    public static final int MAX_EXCLUDED_ITEMS = 512;
    public static final int MAX_RULES = 32;
    public static final FishingCatchFilter DEFAULT = new FishingCatchFilter(0, Set.of(), Set.of());
    public static final TagKey<Item> JUNK = TagKey.create(Registries.ITEM, Better_experience.space("fishing/junk"));
    private static final TagKey<Item> CONFLUENCE_JUNK = tag("confluence:junk");
    private static final TagKey<Item> CRATES = tag("confluence:crate");
    private static final TagKey<Item> QUEST_FISH = tag("confluence:quested_fishes");
    private static final TagKey<Item> WEAPONS = tag("confluence:enchantable/general_weapon");
    private static final int ALL_BITS = (1 << Category.values().length) - 1;

    public static final Codec<FishingCatchFilter> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.intRange(0, ALL_BITS).fieldOf("discarded_categories").forGetter(FishingCatchFilter::discardedCategories),
        ResourceLocation.CODEC.sizeLimitedListOf(MAX_EXCLUDED_ITEMS).fieldOf("excluded_items")
            .forGetter(filter -> List.copyOf(filter.excludedItems())),
        FishingExclusionRule.CODEC.sizeLimitedListOf(MAX_RULES).optionalFieldOf("excluded_rules", List.of())
            .forGetter(filter -> List.copyOf(filter.rules()))
    ).apply(instance, (categories, items, rules) -> new FishingCatchFilter(categories, Set.copyOf(items), Set.copyOf(rules))));

    public static final StreamCodec<FriendlyByteBuf, FishingCatchFilter> STREAM_CODEC = StreamCodec.of((buf, filter) -> {
        buf.writeVarInt(filter.discardedCategories());
        buf.writeCollection(filter.excludedItems(), FriendlyByteBuf::writeResourceLocation);
        buf.writeCollection(filter.rules(), (buffer, rule) -> buffer.writeUtf(rule.source(), FishingExclusionRule.MAX_LENGTH));
    }, buf -> {
        int categories = buf.readVarInt();
        var items = buf.readCollection(FriendlyByteBuf.limitValue(HashSet::new, MAX_EXCLUDED_ITEMS), FriendlyByteBuf::readResourceLocation);
        var rules = buf.readCollection(FriendlyByteBuf.limitValue(HashSet::new, MAX_RULES), buffer -> {
            var rule = FishingExclusionRule.parse(buffer.readUtf(FishingExclusionRule.MAX_LENGTH));
            if (rule == null) throw new io.netty.handler.codec.DecoderException("Invalid fishing exclusion rule");
            return rule;
        });
        return new FishingCatchFilter(categories, items, rules);
    });

    public FishingCatchFilter {
        if (discardedCategories < 0 || discardedCategories > ALL_BITS || excludedItems.size() > MAX_EXCLUDED_ITEMS || rules.size() > MAX_RULES) {
            throw new IllegalArgumentException("Invalid fishing catch filter");
        }
        excludedItems = Set.copyOf(excludedItems);
        rules = Set.copyOf(rules);
    }

    public enum Category {
        FISH("fish"), CRATE("crate"), ACCESSORY("accessory"), GEAR("gear"), JUNK("junk"), OTHER("other");

        private final String key;

        Category(String key) {
            this.key = key;
        }

        public String key() {
            return key;
        }

        private int bit() {
            return 1 << ordinal();
        }
    }

    public boolean keeps(Category category) {
        return (discardedCategories & category.bit()) == 0;
    }

    public FishingCatchFilter toggle(Category category) {
        return new FishingCatchFilter(discardedCategories ^ category.bit(), excludedItems, rules);
    }

    public FishingCatchFilter withExcluded(ResourceLocation id, boolean excluded) {
        var items = new HashSet<>(excludedItems);
        if (excluded && items.size() < MAX_EXCLUDED_ITEMS) items.add(id);
        else if (!excluded) items.remove(id);
        return new FishingCatchFilter(discardedCategories, items, rules);
    }

    public FishingCatchFilter toggleRule(FishingExclusionRule rule) {
        var updated = new HashSet<>(rules);
        if (!updated.remove(rule) && updated.size() < MAX_RULES) updated.add(rule);
        return new FishingCatchFilter(discardedCategories, excludedItems, updated);
    }

    public boolean accepts(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (excludedItems.contains(id) || discardedCategories != 0 && !keeps(category(stack))) return false;
        for (var rule : rules) if (rule.matches(stack, id)) return false;
        return true;
    }

    private static Category category(ItemStack stack) {
        if (OptionalMod.CONFLUENCE.isLoaded() && stack.is(CRATES)) return Category.CRATE;
        if (OptionalMod.CONFLUENCE.isLoaded() && OptionalMod.TERRA_CURIO.isLoaded() && stack.getItem() instanceof BaseCurioItem)
            return Category.ACCESSORY;
        if (stack.is(JUNK) || stack.is(CONFLUENCE_JUNK)) return Category.JUNK;
        if (stack.is(WEAPONS) || stack.isDamageableItem()) return Category.GEAR;
        if (stack.is(ItemTags.FISHES) || stack.is(QUEST_FISH)) return Category.FISH;
        return Category.OTHER;
    }

    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }
}
