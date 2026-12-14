package com.github.edg_thexu.better_experience.module.lootpity;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.*;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.*;
import java.util.function.Consumer;

// 支持普通的稀有物品与空结果加权池，保留函数和抽取次数。
public final class PityLootPools {
    private static final Map<LootPool, Optional<Plan>> PLANS = Collections.synchronizedMap(new WeakHashMap<>());

    private PityLootPools() {
    }

    public static boolean generate(LootPool pool, Consumer<ItemStack> output, LootContext context) {
        LootPity.Attempt attempt = LootPity.current(context);
        if (attempt == null) return false;
        Optional<Plan> plan = PLANS.computeIfAbsent(pool, key -> compile(key, context));
        if (plan.isEmpty()) return false;
        plan.get().generate(pool, output, context, attempt);
        return true;
    }

    private static Optional<Plan> compile(LootPool pool, LootContext context) {
        List<LootPoolEntryContainer> rawEntries = Arrays.asList(pool.entries);
        if (rawEntries.stream().noneMatch(entry -> LootPity.target(entry) != null)) return Optional.empty();
        for (LootPoolEntryContainer entry : rawEntries) {
            if (!(entry instanceof LootItem || entry instanceof EmptyLootItem)) return Optional.empty();
            // 多条目的掉落池中，条目各自的概率条件会改变参与抽取的权重。
            // 特殊组合交给原版计算，避免自行推算边际概率。
            if (rawEntries.size() > 1 && Arrays.stream(entry.conditions).anyMatch(PityChance::supported))
                return Optional.empty();
        }
        List<LootItemCondition> poolConditions = Arrays.asList(pool.conditions);
        if (poolConditions.stream().anyMatch(PityChance::supported)
            && (!(pool.getRolls() instanceof ConstantValue rolls) || rolls.getFloat(context) != 1
            || !(pool.getBonusRolls() instanceof ConstantValue bonus) || bonus.getFloat(context) != 0))
            return Optional.empty();

        List<Candidate> candidates = new ArrayList<>();
        for (var entry : rawEntries) {
            candidates.add(new Candidate((LootPoolSingletonContainer) entry, LootPity.target(entry)));
        }
        return Optional.of(new Plan(candidates, poolConditions, pool.functions));
    }

    private record Candidate(LootPoolSingletonContainer container, Item item) {
    }

    private record Expanded(LootPoolEntry entry, Item item, double chance, int weight, boolean empty) {
    }

    private record Plan(List<Candidate> candidates, List<LootItemCondition> conditions, LootItemFunction[] functions) {
        private void generate(LootPool pool, Consumer<ItemStack> output, LootContext context, LootPity.Attempt attempt) {
            for (LootItemCondition condition : conditions) {
                if (!PityChance.supported(condition) && !condition.test(context)) return;
            }
            double gate = 1;
            for (LootItemCondition condition : conditions) {
                if (PityChance.supported(condition)) gate *= PityChance.probability(condition, context);
            }
            if (gate <= 0) return;
            Consumer<ItemStack> decorated = LootItemFunction.decorate(LootItemFunctions.compose(functions), output, context);
            int rolls = pool.getRolls().getInt(context)
                + net.minecraft.util.Mth.floor(pool.getBonusRolls().getFloat(context) * context.getLuck());
            for (int roll = 0; roll < rolls; roll++) {
                List<Expanded> entries = new ArrayList<>();
                // 单独计算概率条件，避免调用 expand 时再次判定同一次掉落。
                nextCandidate:
                for (Candidate candidate : candidates) {
                    double chance = 1;
                    for (var condition : candidate.container.conditions) {
                        if (PityChance.supported(condition)) chance *= PityChance.probability(condition, context);
                        else if (!condition.test(context)) continue nextCandidate;
                    }
                    var entry = candidate.container.entry;
                    int weight = entry.getWeight(context.getLuck());
                    if (weight > 0)
                        entries.add(new Expanded(entry, candidate.item, chance, weight, candidate.container instanceof EmptyLootItem));
                }
                double total = entries.stream().mapToDouble(Expanded::weight).sum();
                if (total <= 0) continue;
                double[] scores = new double[entries.size()];
                for (int i = 0; i < scores.length; i++) {
                    Expanded entry = entries.get(i);
                    double base = gate * entry.chance * entry.weight / total;
                    if (!entry.empty) scores[i] = entry.item == null ? base : attempt.score(entry.item, base);
                }
                double[] probabilities = PityRolls.probabilities(scores, true);
                double random = context.getRandom().nextDouble();
                for (int i = 0; i < probabilities.length; i++) {
                    random -= probabilities[i];
                    if (random < 0) {
                        entries.get(i).entry.createItemStack(decorated, context);
                        break;
                    }
                }
            }
        }
    }
}
