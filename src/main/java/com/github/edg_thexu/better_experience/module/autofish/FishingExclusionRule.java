package com.github.edg_thexu.better_experience.module.autofish;

import com.google.re2j.Pattern;
import com.google.re2j.PatternSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

import java.util.function.BiPredicate;

public final class FishingExclusionRule {
    public static final int MAX_LENGTH = 64;
    public static final Codec<FishingExclusionRule> CODEC = Codec.STRING.comapFlatMap(
        value -> {
            var rule = parse(value);
            return rule == null ? DataResult.error(() -> "Invalid fishing exclusion rule") : DataResult.success(rule);
        }, FishingExclusionRule::source);

    private final String source;
    private final BiPredicate<ItemStack, ResourceLocation> matcher;

    private FishingExclusionRule(String source, BiPredicate<ItemStack, ResourceLocation> matcher) {
        this.source = source;
        this.matcher = matcher;
    }

    public static FishingExclusionRule parse(String source) {
        if (source.length() < 2 || source.length() > MAX_LENGTH) return null;
        if (source.charAt(0) == '#') {
            var id = ResourceLocation.tryParse(source.substring(1));
            if (id == null || id.getPath().isEmpty()) return null;
            var tag = TagKey.create(Registries.ITEM, id);
            return new FishingExclusionRule("#" + id, (stack, itemId) -> stack.is(tag));
        }
        if (source.charAt(0) == '/') {
            try {
                var regex = Pattern.compile(source.substring(1));
                return new FishingExclusionRule(source, (stack, id) -> regex.matcher(id.toString()).find());
            } catch (PatternSyntaxException ignored) {
                return null;
            }
        }
        return null;
    }

    public String source() {
        return source;
    }

    public boolean matches(ItemStack stack, ResourceLocation id) {
        return matcher.test(stack, id);
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof FishingExclusionRule rule && source.equals(rule.source);
    }

    @Override
    public int hashCode() {
        return source.hashCode();
    }
}
