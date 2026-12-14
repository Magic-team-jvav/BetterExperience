package com.github.edg_thexu.better_experience.module.potionbag;

import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.init.ModDataMaps;
import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.github.edg_thexu.better_experience.module.autopotion.ForbiddenConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionUtils;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.item.potion.AbstractPotionItem;
import org.confluence.mod.common.item.potion.EffectPotionItem;
import oshi.util.tuples.Pair;

import java.util.ArrayList;
import java.util.List;

// 物品规则可在服务端单独使用。
public final class PotionEffectRules {
    private PotionEffectRules() {
    }

    public static boolean isPotion(ItemStack stack) {
        return isStandardPotion(stack)
            || OptionalMod.CONFLUENCE.isLoaded() && stack.getItem() instanceof AbstractPotionItem;
    }

    private static boolean isStandardPotion(ItemStack stack) {
        return stack.getItem() instanceof PotionItem
            || (stack.hasTag() && stack.getUseAnimation() == UseAnim.DRINK);
    }

    private static boolean allowed(MobEffectInstance instance, boolean includeHarmful) {
        MobEffect effect = instance.getEffect();
        var config = ForbiddenConfig.getInstance();
        if (effect.isInstantenous() || config.isEffectForbidden(effect, instance.getAmplifier())
            || config.isModForbidden(BuiltInRegistries.MOB_EFFECT.getKey(effect).getNamespace()))
            return false;
        return includeHarmful || effect.getCategory() != MobEffectCategory.HARMFUL
            || OptionalMod.CONFLUENCE.isLoaded() && (effect == ModEffects.WATER_CANDLE.get() || effect == ModEffects.PEACE_CANDLE.get());
    }

    public static List<Pair<MobEffect, Integer>> effects(ItemStack stack) {
        var effects = extractEffects(stack, false);
        effects.removeIf(effect -> !meetsPermanentThreshold(effect.getA(), stack.getCount(), CommonConfig.AUTO_POTION_STACK_SIZE.get()));
        return effects;
    }

    public static List<Pair<MobEffect, Integer>> potionEffects(ItemStack stack) {
        return isPotion(stack) ? extractEffects(stack, true) : List.of();
    }

    static boolean meetsPermanentThreshold(MobEffect effect, int count, int fallback) {
        Integer configured = BuiltInRegistries.MOB_EFFECT.getResourceKey(effect).flatMap(BuiltInRegistries.MOB_EFFECT::getHolder).map(holder -> holder.getData(ModDataMaps.PERMANENT_POTION_THRESHOLD)).orElse(null);
        int threshold = configured == null ? fallback : configured;
        return threshold > 0 && count >= threshold;
    }

    private static List<Pair<MobEffect, Integer>> extractEffects(ItemStack stack, boolean includeHarmful) {
        var effects = new ArrayList<Pair<MobEffect, Integer>>();
        if (stack.isEmpty() || ForbiddenConfig.getInstance().isItemForbidden(stack.getItem())) return effects;
        if (OptionalMod.CONFLUENCE.isLoaded() && stack.getItem() instanceof EffectPotionItem potion) {
            if (allowed(potion.data.create(), includeHarmful))
                effects.add(new Pair<>(potion.data.effect().get(), potion.data.amplifier()));
            return effects;
        }
        var food = stack.getItem().getFoodProperties(stack, null);
        if (food != null) for (var possible : food.getEffects()) {
            var effect = possible.getFirst();
            if (allowed(effect, includeHarmful)) effects.add(new Pair<>(effect.getEffect(), effect.getAmplifier()));
        }
        if (isStandardPotion(stack)) {
            for (var effect : PotionUtils.getMobEffects(stack)) {
                if (allowed(effect, includeHarmful)) effects.add(new Pair<>(effect.getEffect(), effect.getAmplifier()));
            }
        }
        return effects;
    }
}
