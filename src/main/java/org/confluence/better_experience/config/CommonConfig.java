package org.confluence.better_experience.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class CommonConfig {
    public static ModConfigSpec.BooleanValue ANTI_RAGE_MODE;
    public static ModConfigSpec.IntValue POTION_BAG_EFFECT_COUNT;
    public static ModConfigSpec.BooleanValue RARE_DROP_PITY;
    public static ModConfigSpec.BooleanValue AUTO_POTION_OPEN;
    public static ModConfigSpec.IntValue AUTO_POTION_STACK_SIZE;
    public static ModConfigSpec.BooleanValue INSTANTLY_DRINK;
    public static ModConfigSpec.IntValue AMMO_SAVER_STACK_SIZE;
    public static ModConfigSpec.BooleanValue NO_CONSUME_SUMMONER;
    public static ModConfigSpec.BooleanValue FORBIDDEN_MAGIC_BOOM_STAFF;
    public static ModConfigSpec.BooleanValue FILL_LIFE_ON_RESPAWN;
    public static ModConfigSpec.BooleanValue AUTO_SAVE_MONEY;
    public static ModConfigSpec.BooleanValue QUICK_JEI_FETCH;
    public static ModConfigSpec.BooleanValue STONE_SAPLING_TREE_NO_STRICT;
    public static ModConfigSpec.BooleanValue HERB_GROWTH_NO_STRICT;
    public static ModConfigSpec.BooleanValue VALID_BONEMEAL_TARGET;
    public static ModConfigSpec.BooleanValue NO_NATURAL_MONSTERS_DURING_BOSS;
    public static ModConfigSpec.BooleanValue BOSS_EXCHANGE;
    public static ModConfigSpec.BooleanValue BOSS_BAG_SHOP;

    public static ModConfigSpec init() {
        final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

        BUILDER.push("Item");
        POTION_BAG_EFFECT_COUNT = BUILDER.comment("随身药水袋中触发常驻效果所需的同种药水数量。触发时不消耗物品。")
            .translation("better_experience.configuration.potion_bag_effect_count")
            .defineInRange("potion_bag_effect_count", 10, 1, 9999);

        AUTO_POTION_OPEN = BUILDER
            .comment("自动应用药水效果且不消耗药水，支持物品栏、保险箱、存钱罐和末影箱。")
            .define("auto_potion_open", true);
        AUTO_POTION_STACK_SIZE = BUILDER
            .comment("自动应用且不消耗药水所需的堆叠数量。")
            .defineInRange("auto_potion_stack_size", 10, 1, 9999);

        INSTANTLY_DRINK = BUILDER
            .comment("立即饮用。")
            .define("instantly_drink", false);

        AMMO_SAVER_STACK_SIZE = BUILDER
            .comment("一组弹药达到此数量时免消耗。0 表示自动：普通堆叠 64，扩展堆叠 100。")
            .defineInRange("ammo_saver_stack_size", 0, 0, 9999);
        NO_CONSUME_SUMMONER = BUILDER
            .comment("使用召唤物品时免消耗。")
            .define("no_consume_summoner", false);
        FORBIDDEN_MAGIC_BOOM_STAFF = BUILDER
            .comment("禁止使用法爆魔杖。")
            .define("forbidden_magic_boom_staff", false);

        BUILDER.pop();
        BUILDER.push("Player");

        FILL_LIFE_ON_RESPAWN = BUILDER
            .comment("重生时恢复满生命。")
            .define("fill_life_on_respawn", false);
        AUTO_SAVE_MONEY = BUILDER
            .comment("自动收纳钱币。")
            .define("auto_save_money", true);
        QUICK_JEI_FETCH = BUILDER
            .comment("允许使用 JEI 的配方转移按钮，从附近的箱子和木桶补足背包缺少的材料。")
            .define("quick_jei_fetch", true);
        BUILDER.pop();
        BUILDER.push("World");

        STONE_SAPLING_TREE_NO_STRICT = BUILDER
            .comment("放宽石树苗的生长条件。")
            .define("stone_sapling_tree_no_strict", false);
        HERB_GROWTH_NO_STRICT = BUILDER
            .comment("放宽草药的生长条件。")
            .define("herb_growth_no_strict", false);
        VALID_BONEMEAL_TARGET = BUILDER
            .comment("允许对支持的植物使用骨粉。")
            .define("valid_bonemeal_target", true);

        BUILDER.pop();
        BUILDER.push("Entity");

        RARE_DROP_PITY = BUILDER
            .comment("击杀敌怪或开启宝藏袋后，累计满足条件的稀有掉落概率。"
                + "按玩家和战利品来源记录进度，已掉落的条目在本轮集齐前停止累计。"
                + "以服务端设置为准，默认关闭。")
            .translation("better_experience.configuration.rare_drop_pity")
            .define("rare_drop_pity", false);

        NO_NATURAL_MONSTERS_DURING_BOSS = BUILDER
            .comment("存活首领周围 192 格内禁止敌对生物自然生成。"
                + "已存在的生物、首领召唤、刷怪笼和被动生物沿用原有规则。"
                + "多人游戏以服务端设置为准。")
            .define("no_natural_monsters_during_boss", false);
        BOSS_EXCHANGE = BUILDER.comment("允许使用首领战利品兑换台。仅在安装汇流来世时生效。")
            .translation("better_experience.configuration.boss_exchange")
            .define("boss_exchange", true);
        BOSS_BAG_SHOP = BUILDER.comment("允许在首领宝藏袋商店购买宝藏袋。仅在安装汇流来世时生效。")
            .translation("better_experience.configuration.boss_bag_shop")
            .define("boss_bag_shop", true);

        BUILDER.pop();

        BUILDER.push("AntiRage");
        ANTI_RAGE_MODE = BUILDER
            .comment("启用连续死亡辅助。服务端设置，默认关闭。")
            .define("anti_rage_mode", false);
        BUILDER.pop();

        SPEC = BUILDER.build();
        return SPEC;
    }

    public static ModConfigSpec SPEC;
}
