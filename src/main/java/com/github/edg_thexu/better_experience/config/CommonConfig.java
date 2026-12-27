package com.github.edg_thexu.better_experience.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class CommonConfig {
    public static ForgeConfigSpec.IntValue AUTO_FISH_INTERVAL;
    public static ForgeConfigSpec.IntValue AUTO_SELL_INTERVAL;

    //************************* Item *************************
    /**
     * 是否开启药水无限续杯
     */
    public static ForgeConfigSpec.BooleanValue AUTO_POTION_OPEN;
    /**
     * 持续获得药水效果所需的数量
     */
    public static ForgeConfigSpec.IntValue AUTO_POTION_STACK_SIZE;
    public static ForgeConfigSpec.IntValue POTION_BAG_EFFECT_COUNT;
    /**
     * 瞬间喝药
     */
    public static ForgeConfigSpec.BooleanValue INSTANTLY_DRINK;
    /**
     * 无限弹药数量
     */
    public static ForgeConfigSpec.IntValue AMMO_SAVER_STACK_SIZE;
    /**
     * 召唤BOSS无需消耗召唤物品
     */
    public static ForgeConfigSpec.BooleanValue NO_CONSUME_SUMMONER;

    /**
     * 服务器禁用法爆魔杖
     */
    public static ForgeConfigSpec.BooleanValue FORBIDDEN_MAGIC_BOOM_STAFF;

    //************************** Player ****************************
    /**
     * 重生时填满生命值
     */
    public static ForgeConfigSpec.BooleanValue FILL_LIFE_ON_RESPAWN;
    /**
     * 挖矿速度++
     */
    public static ForgeConfigSpec.DoubleValue BLOCK_BREAK_SPEED_MULTIPLIER;
    /**
     * 自动存钱
     */
    public static ForgeConfigSpec.BooleanValue AUTO_SAVE_MONEY;
    /**
     * jei从附近箱子取出材料
     */
    public static ForgeConfigSpec.BooleanValue QUICK_JEI_FETCH;
    public static ForgeConfigSpec.BooleanValue RARE_DROP_PITY;
    public static ForgeConfigSpec.BooleanValue BOSS_EXCHANGE;
    public static ForgeConfigSpec.BooleanValue BOSS_BAG_SHOP;
    public static ForgeConfigSpec.BooleanValue NO_NATURAL_MONSTERS_DURING_BOSS;
    /**
     * jei从附近箱子取出材料的距离
     */
    public static ForgeConfigSpec.IntValue QUICK_JEI_FETCH_DISTANCE;

    //*************************** World *****************************
     /**
     * 宝石树种植无限制
     */
    public static ForgeConfigSpec.BooleanValue STONE_SAPLING_TREE_NO_STRICT;
    /**
     * 草药种植无限制
     */
    public static ForgeConfigSpec.BooleanValue HERB_GROWTH_NO_STRICT;
    /**
     * 骨粉催熟
     */
    public static ForgeConfigSpec.BooleanValue VALID_BONEMEAL_TARGET;

    public static ForgeConfigSpec init(ForgeConfigSpec.Builder BUILDER) {

        // 药水无线续杯
        AUTO_POTION_OPEN = BUILDER.translation("better_experience.configuration.auto_potion_open")
            .define("auto_potion_open", true);
        POTION_BAG_EFFECT_COUNT = BUILDER.translation("better_experience.configuration.potion_bag_effect_count")
            .defineInRange("potion_bag_effect_count", 10, 1, 9999);
        AUTO_POTION_STACK_SIZE = BUILDER.translation("better_experience.configuration.auto_potion_stack_size")
            .defineInRange("auto_potion_stack_size", 10, 1, 64);
        INSTANTLY_DRINK = BUILDER.translation("better_experience.configuration.instantly_drink")
            .define("instantly_drink", false);

        // 无限弹药
        AMMO_SAVER_STACK_SIZE = BUILDER.translation("better_experience.configuration.ammo_saver_stack_size")
            .defineInRange("ammo_saver_stack_size", 0, 0, 9999);
        NO_CONSUME_SUMMONER = BUILDER.translation("better_experience.configuration.no_consume_summoner")
            .define("no_consume_summoner", false);
        FORBIDDEN_MAGIC_BOOM_STAFF = BUILDER.translation("better_experience.configuration.forbidden_magic_boom_staff")
            .define("forbidden_magic_boom_staff", false);

        FILL_LIFE_ON_RESPAWN = BUILDER.translation("better_experience.configuration.fill_life_on_respawn")
            .define("fill_life_on_respawn", false);
        BLOCK_BREAK_SPEED_MULTIPLIER = BUILDER.translation("better_experience.configuration.block_break_speed_multiplier")
            .defineInRange("block_break_speed_multiplier", 1, 0.1, 100.0);
        AUTO_SAVE_MONEY = BUILDER.translation("better_experience.configuration.auto_save_money")
            .define("auto_save_money", true);
        NO_NATURAL_MONSTERS_DURING_BOSS = BUILDER.translation("better_experience.configuration.no_natural_monsters_during_boss")
            .define("no_natural_monsters_during_boss", false);
        BOSS_EXCHANGE = BUILDER.translation("better_experience.configuration.boss_exchange")
            .define("boss_exchange", true);
        BOSS_BAG_SHOP = BUILDER.translation("better_experience.configuration.boss_bag_shop")
            .define("boss_bag_shop", true);
        RARE_DROP_PITY = BUILDER.translation("better_experience.configuration.rare_drop_pity")
            .define("rare_drop_pity", false);
        QUICK_JEI_FETCH = BUILDER.translation("better_experience.configuration.quick_jei_fetch")
            .define("quick_jei_fetch", true);
        QUICK_JEI_FETCH_DISTANCE = BUILDER.translation("better_experience.configuration.quick_jei_fetch_distance")
            .defineInRange("quick_jei_fetch_distance", 5, 1, 30);

        STONE_SAPLING_TREE_NO_STRICT = BUILDER.translation("better_experience.configuration.stone_sapling_tree_no_strict")
            .define("stone_sapling_tree_no_strict", false);
        HERB_GROWTH_NO_STRICT = BUILDER.translation("better_experience.configuration.herb_growth_no_strict")
            .define("herb_growth_no_strict", false);
        VALID_BONEMEAL_TARGET = BUILDER.translation("better_experience.configuration.valid_bonemeal_target")
            .define("valid_bonemeal_target", true);

        BUILDER.push("Machines");
        AUTO_FISH_INTERVAL = BUILDER.translation("better_experience.configuration.auto_fish_interval")
            .defineInRange("auto_fish_interval", 360, 1, 72000);
        AUTO_SELL_INTERVAL = BUILDER.translation("better_experience.configuration.auto_sell_interval")
            .defineInRange("auto_sell_interval", 4, 1, 72000);
        BUILDER.pop();

        SPEC = BUILDER.build();
        return SPEC;
    }

    public static ForgeConfigSpec SPEC;
}
