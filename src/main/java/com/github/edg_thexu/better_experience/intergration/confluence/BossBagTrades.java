package com.github.edg_thexu.better_experience.intergration.confluence;

import com.github.edg_thexu.better_experience.module.lootpity.LootPity;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.storage.loot.LootTable;
import org.confluence.mod.common.component.LootComponent;
import org.confluence.mod.common.component.ValueComponent;
import org.confluence.mod.common.data.GamePhase;
import org.confluence.mod.common.data.map.TreasureBagDrop;
import org.confluence.mod.common.data.saved.KillBoard;
import org.confluence.mod.common.init.ModDataComponentTypes;
import org.confluence.mod.common.init.ModDataMaps;
import org.confluence.mod.common.init.entity.BossEntities;
import org.confluence.mod.common.init.item.ModItems;
import org.confluence.mod.common.init.item.TreasureBagItems;
import org.confluence.mod.common.item.common.TreasureBagItem;
import org.jetbrains.annotations.Nullable;

import java.util.*;

import static com.github.edg_thexu.better_experience.init.ModDataMaps.BOSS_BAG_STAGE;

public final class BossBagTrades {
    private static final int COPPER_PER_SILVER = 100;
    private static final int COPPER_PER_GOLD = 10_000;

    private BossBagTrades() {
    }

    private static Map<TreasureBagItem, ResourceLocation> unlockedBags(ServerLevel level, BlockPos pos) {
        Map<TreasureBagItem, Set<EntityType<?>>> bags = new LinkedHashMap<>();
        for (EntityType<?> boss : BuiltInRegistries.ENTITY_TYPE) {
            TreasureBagDrop drop = ModDataMaps.getEntityData(ModDataMaps.TREASURE_BAG, boss);
            if (drop != null && drop.item() instanceof TreasureBagItem bag) {
                bags.computeIfAbsent(bag, ignored -> new LinkedHashSet<>()).add(boss);
            }
        }
        var registries = level.getServer().getLootData();
        Map<TreasureBagItem, ResourceLocation> unlocked = new LinkedHashMap<>();
        for (var entry : bags.entrySet()) {
            TreasureBagItem bag = entry.getKey();
            if (!defeated(entry.getValue(), bag)) continue;
            ResourceLocation table = bag.lootTable.withSuffix(bag.suffix.apply(level, pos));
            if (registries.getLootTable(table) != LootTable.EMPTY) unlocked.put(bag, table);
        }
        return unlocked;
    }

    public static MerchantOffers exchanges(ServerLevel level, BlockPos pos, Player player) {
        MerchantOffers offers = new SelectedOffers();
        var registries = level.getServer().getLootData();
        Map<ResourceLocation, Set<Item>> catalog = new HashMap<>();
        for (var entry : unlockedBags(level, pos).entrySet()) {
            TreasureBagItem bag = entry.getKey();
            ResourceLocation defaultTable = entry.getValue();
            Map<ItemStack, ResourceLocation> variants = new LinkedHashMap<>();
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(bag)) addVariant(variants, bag, stack, defaultTable, player.isCreative());
            }
            if (variants.isEmpty()) {
                addVariant(variants, bag, bag.getDefaultInstance(), defaultTable, player.isCreative());
            }
            for (var variant : variants.entrySet()) {
                Set<Item> items = catalog.computeIfAbsent(variant.getValue(), table -> {
                    Set<Item> result = new LinkedHashSet<>();
                    readTable(level, table, new HashSet<>(), result);
                    return result;
                });
                for (Item item : items) {
                    ItemStack cost = variant.getKey();
                    ResourceLocation table = variant.getValue();
                    offers.add(new MerchantOffer(cost, item.getDefaultInstance(), Integer.MAX_VALUE, 0, 0) {
                        @Override
                        public boolean satisfiedBy(ItemStack first, ItemStack second) {
                            return super.satisfiedBy(first, second)
                                && selectedTable(first, defaultTable, player.isCreative()).equals(table);
                        }
                    });
                }
            }
        }
        return offers;
    }

    public static MerchantOffers purchases(ServerLevel level, BlockPos pos) {
        MerchantOffers offers = new SelectedOffers();
        for (var entry : unlockedBags(level, pos).entrySet()) {
            TreasureBagItem bag = entry.getKey();
            ItemStack purchase = bag.getDefaultInstance();
            purchase.set(ModDataComponentTypes.LOOT, new LootComponent(entry.getValue()));
            addPurchase(offers, purchase, discounts(bag));
        }
        return offers;
    }

    private static final class SelectedOffers extends MerchantOffers {
        @Override
        public @Nullable MerchantOffer getRecipeFor(ItemStack first, ItemStack second, int selection) {
            if (selection < 0 || selection >= size()) return null;
            // 原版第 0 行会搜索其他交易。商店中的同类货币和兑换台中的同种袋子可能匹配多行。
            MerchantOffer offer = get(selection);
            return offer.satisfiedBy(first, second) ? offer : null;
        }
    }

    private static ResourceLocation selectedTable(ItemStack stack, ResourceLocation fallback, boolean creative) {
        LootComponent loot = stack.get(ModDataComponentTypes.LOOT);
        if (loot != null && loot.value() != null) return loot.value();
        if (creative) return fallback;
        String legacy = stack.hasTag() ? stack.getTag().getString("lootTable") : "";
        ResourceLocation id = ResourceLocation.tryParse(legacy);
        return legacy.isEmpty() || id == null ? fallback : id;
    }

    private static void addVariant(Map<ItemStack, ResourceLocation> variants, TreasureBagItem bag, ItemStack stack,
                                   ResourceLocation fallback, boolean creative) {
        ResourceLocation table = selectedTable(stack, fallback, creative);
        if (!table.getNamespace().equals(bag.lootTable.getNamespace())
            || !table.getPath().startsWith(bag.lootTable.getPath() + "/")) return;
        if (!variants.containsValue(table)) variants.put(stack.copyWithCount(1), table);
    }

    // 只枚举候选条目，不执行随机抽取或开袋回调。
    private static void readTable(ServerLevel level, ResourceLocation key,
                                  Set<ResourceLocation> visited, Set<Item> items) {
        if (!visited.add(key)) return;
        var table = level.getServer().getLootData().getLootTable(key);
        if (table == LootTable.EMPTY) return;
        var json = net.minecraft.world.level.storage.loot.Deserializers.createLootTableSerializer().create().toJsonTree(table, LootTable.class);
        readPools(level, json.getAsJsonObject(), visited, items);
    }

    private static void readPools(ServerLevel level, JsonObject table,
                                  Set<ResourceLocation> visited, Set<Item> items) {
        var pools = table.getAsJsonArray("pools");
        if (pools == null) return;
        for (JsonElement pool : pools) {
            var entries = pool.getAsJsonObject().getAsJsonArray("entries");
            if (entries == null) continue;
            for (JsonElement entry : entries) readEntry(level, entry.getAsJsonObject(), visited, items);
        }
    }

    private static void readEntry(ServerLevel level, JsonObject entry,
                                  Set<ResourceLocation> visited, Set<Item> items) {
        String type = entry.get("type").getAsString();
        switch (type) {
            case "minecraft:item" -> {
                ResourceLocation id = ResourceLocation.tryParse(entry.get("name").getAsString());
                if (id == null) return;
                Item item = BuiltInRegistries.ITEM.get(id);
                if (item != Items.AIR && LootPity.rare(item) && !(item instanceof TreasureBagItem)) items.add(item);
            }
            case "minecraft:loot_table" -> {
                JsonElement value = entry.has("name") ? entry.get("name") : entry.get("value");
                if (value == null) return;
                if (value.isJsonObject()) {
                    readPools(level, value.getAsJsonObject(), visited, items);
                } else {
                    ResourceLocation id = ResourceLocation.tryParse(value.getAsString());
                    if (id != null) readTable(level, id, visited, items);
                }
            }
            case "minecraft:alternatives", "minecraft:group", "minecraft:sequence" -> {
                for (JsonElement child : entry.getAsJsonArray("children")) {
                    readEntry(level, child.getAsJsonObject(), visited, items);
                }
            }
            case "confluence:percentage" -> {
                for (JsonElement element : entry.getAsJsonArray("rules")) {
                    JsonObject rule = element.getAsJsonObject();
                    if (rule.get("percent").getAsDouble() > 0) {
                        readEntry(level, rule.getAsJsonObject("entry"), visited, items);
                    }
                }
            }
        }
    }

    private static boolean defeated(Set<EntityType<?>> bosses, TreasureBagItem bag) {
        KillBoard board = KillBoard.INSTANCE;
        if (bag == TreasureBagItems.THE_TWINS_TREASURE_BAG.get()) return board.isTwinsDefeated();
        return bosses.stream().anyMatch(board::isDefeated);
    }

    private static int discounts(TreasureBagItem bag) {
        Integer mappedStage = bag.builtInRegistryHolder().getData(BOSS_BAG_STAGE);
        int stage = mappedStage == null ? 0 : mappedStage;
        KillBoard board = KillBoard.INSTANCE;
        int steps = 0;
        if (stage < 1 && board.isFleshDefeated()) steps++;
        if (stage < 2 && board.isDefeated(BossEntities.PLANTERA.get())) steps++;
        var golem = BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.fromNamespaceAndPath("confluence", "golem"));
        if (stage < 3 && (board.getGamePhase().isAtLeast(GamePhase.GOLEM)
            || golem.filter(board::isDefeated).isPresent())) steps++;
        return steps;
    }

    private static void addPurchase(MerchantOffers offers, ItemStack bag, int discounts) {
        long base = 2L * ValueComponent.getValue(bag, 0) + 12L * COPPER_PER_GOLD;
        // 原版交易支持两种货币，用金与银结算；有零头时向上取整到一银币。
        long silverTotal = (base * (4 - discounts) + 4L * COPPER_PER_SILVER - 1) / (4L * COPPER_PER_SILVER);
        long gold = silverTotal / 100;
        int silver = (int) (silverTotal % 100);
        if (gold > ModItems.GOLD_COIN.get().getMaxStackSize()
            || silver > ModItems.SILVER_COIN.get().getMaxStackSize()) return;
        if (gold == 0) {
            if (silver > 0)
                offers.add(new MerchantOffer(new ItemStack(ModItems.SILVER_COIN.get(), silver), bag, Integer.MAX_VALUE, 0, 0));
            return;
        }
        ItemStack first = new ItemStack(ModItems.GOLD_COIN.get(), (int) gold);
        ItemStack second = silver == 0 ? ItemStack.EMPTY : new ItemStack(ModItems.SILVER_COIN.get(), silver);
        offers.add(new MerchantOffer(first, second, bag, Integer.MAX_VALUE, 0, 0));
    }
}
