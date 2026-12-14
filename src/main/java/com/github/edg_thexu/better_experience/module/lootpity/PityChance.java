package com.github.edg_thexu.better_experience.module.lootpity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceWithLootingCondition;

public final class PityChance {
    private PityChance() {
    }

    public static boolean supported(LootItemCondition condition) {
        return condition instanceof LootItemRandomChanceCondition
            || condition instanceof LootItemRandomChanceWithLootingCondition
            || BuiltInRegistries.LOOT_CONDITION_TYPE.getKey(condition.getType()).toString().equals("confluence:difficulty_chance");
    }

    public static double probability(LootItemCondition condition, LootContext context) {
        double value;
        if (condition instanceof LootItemRandomChanceCondition chance) {
            value = chance.probability;
        } else if (condition instanceof LootItemRandomChanceWithLootingCondition chance) {
            value = chance.percent + context.getLootingModifier() * chance.lootingMultiplier;
        } else {
            value = ConfluencePityChance.probability(condition, context);
        }
        return Double.isFinite(value) ? Math.max(0, Math.min(1, value)) : 0;
    }
}
