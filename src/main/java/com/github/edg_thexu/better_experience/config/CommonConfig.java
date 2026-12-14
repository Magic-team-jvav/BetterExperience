package com.github.edg_thexu.better_experience.config;

import net.minecraftforge.common.ForgeConfigSpec;

public class CommonConfig {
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

    //**************************** Entity ****************************
    /**
     * 禁止史莱姆死亡时生成熔岩
     */
    public static ForgeConfigSpec.BooleanValue SLIME_DIE_NO_LAVA;

    public static ForgeConfigSpec init(ForgeConfigSpec.Builder BUILDER) {

        // 药水无线续杯
        AUTO_POTION_OPEN = BUILDER
            .comment("随身携带足量药水时持续获得效果。")
                .define("auto_potion_open", true);
        POTION_BAG_EFFECT_COUNT = BUILDER.comment("随身药水袋中触发常驻效果所需的同种药水数量。").defineInRange("potion_bag_effect_count", 10, 1, 9999);
        AUTO_POTION_STACK_SIZE = BUILDER
            .comment("持续获得效果所需的药水数量。")
                .defineInRange("auto_potion_stack_size", 10, 1, 64);
        INSTANTLY_DRINK = BUILDER
            .comment("立即喝下药水。")
                .define("instantly_drink", false);

        // 无限弹药
        AMMO_SAVER_STACK_SIZE = BUILDER
            .comment("弹药免耗阈值。填 0 时普通堆叠为 64，扩展堆叠为 100。")
            .defineInRange("ammo_saver_stack_size", 0, 0, 9999);
        NO_CONSUME_SUMMONER = BUILDER
            .comment("召唤首领时保留召唤物品。")
                .define("no_consume_summoner", false);
        FORBIDDEN_MAGIC_BOOM_STAFF = BUILDER
            .comment("禁用法爆魔杖。")
                .define("forbidden_magic_boom_staff", false);

        FILL_LIFE_ON_RESPAWN = BUILDER
            .comment("复活时恢复全部生命值。")
                .define("fill_life_on_respawn", false);
        BLOCK_BREAK_SPEED_MULTIPLIER = BUILDER
            .comment("方块破坏速度倍率。")
                .defineInRange("block_break_speed_multiplier", 1, 0.1, 100.0);
        AUTO_SAVE_MONEY = BUILDER
            .comment("携带猪猪存钱罐时自动存入钱币。")
                .define("auto_save_money", true);
        NO_NATURAL_MONSTERS_DURING_BOSS = BUILDER.comment("存活首领周围 192 格内禁止敌对生物自然生成。").define("no_natural_monsters_during_boss", false);
        BOSS_EXCHANGE = BUILDER.comment("允许用首领宝藏袋兑换战利品。").define("boss_exchange", true);
        BOSS_BAG_SHOP = BUILDER.comment("允许购买本世界已击败首领的宝藏袋。").define("boss_bag_shop", true);
        RARE_DROP_PITY = BUILDER.comment("按玩家累计敌怪和宝藏袋的稀有掉落概率。").translation("better_experience.configuration.rare_drop_pity").define("rare_drop_pity", false);
        QUICK_JEI_FETCH = BUILDER
            .comment("允许 JEI 从附近容器补足配方材料。")
                .define("quick_jei_fetch", true);
        QUICK_JEI_FETCH_DISTANCE = BUILDER
            .comment("JEI 从附近容器补料的搜索半径。")
                .defineInRange("quick_jei_fetch_distance", 5, 1, 30);

        STONE_SAPLING_TREE_NO_STRICT = BUILDER
            .comment("放宽石树苗的自然生长条件。")
                .define("stone_sapling_tree_no_strict", false);
        HERB_GROWTH_NO_STRICT = BUILDER
            .comment("放宽草药开花条件。")
                .define("herb_growth_no_strict", false);
        VALID_BONEMEAL_TARGET = BUILDER
            .comment("允许使用骨粉催熟石树苗。")
                .define("valid_bonemeal_target", true);

        SLIME_DIE_NO_LAVA = BUILDER
            .comment("阻止熔岩史莱姆死亡时生成熔岩。")
                .define("slime_die_no_lava", true);

        SPEC = BUILDER.build();
        return SPEC;
    }

    public static ForgeConfigSpec SPEC;
}
