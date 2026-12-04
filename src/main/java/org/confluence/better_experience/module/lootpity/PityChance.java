package org.confluence.better_experience.module.lootpity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithEnchantedBonusCondition;

public final class PityChance {
    private PityChance() {
    }

    public static boolean supported(LootItemCondition condition) {
        return condition instanceof LootItemRandomChanceCondition
            || condition instanceof LootItemRandomChanceWithEnchantedBonusCondition
            || BuiltInRegistries.LOOT_CONDITION_TYPE.getKey(condition.getType()).toString().equals("confluence:difficulty_chance");
    }

    public static double probability(LootItemCondition condition, LootContext context) {
        double value;
        if (condition instanceof LootItemRandomChanceCondition(
            net.minecraft.world.level.storage.loot.providers.number.NumberProvider chance1
        )) {
            value = chance1.getFloat(context);
        } else if (condition instanceof LootItemRandomChanceWithEnchantedBonusCondition(
            float unenchantedChance, net.minecraft.world.item.enchantment.LevelBasedValue enchantedChance,
            net.minecraft.core.Holder<net.minecraft.world.item.enchantment.Enchantment> enchantment
        )) {
            int level = context.getParamOrNull(LootContextParams.ATTACKING_ENTITY) instanceof LivingEntity killer
                ? EnchantmentHelper.getEnchantmentLevel(enchantment, killer) : 0;
            value = level > 0 ? enchantedChance.calculate(level) : unenchantedChance;
        } else {
            value = ConfluencePityChance.probability(condition, context);
        }
        return Double.isFinite(value) ? Math.clamp(value, 0, 1) : 0;
    }
}
