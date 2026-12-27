package org.confluence.better_experience.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public class CommonConfig {
    public static ModConfigSpec.IntValue AUTO_FISH_INTERVAL;
    public static ModConfigSpec.IntValue AUTO_SELL_INTERVAL;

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
        POTION_BAG_EFFECT_COUNT = BUILDER.translation("better_experience.configuration.potion_bag_effect_count")
            .defineInRange("potion_bag_effect_count", 10, 1, 9999);

        AUTO_POTION_OPEN = BUILDER.translation("better_experience.configuration.auto_potion_open")
            .define("auto_potion_open", true);
        AUTO_POTION_STACK_SIZE = BUILDER.translation("better_experience.configuration.auto_potion_stack_size")
            .defineInRange("auto_potion_stack_size", 10, 1, 9999);

        INSTANTLY_DRINK = BUILDER.translation("better_experience.configuration.instantly_drink")
            .define("instantly_drink", false);

        AMMO_SAVER_STACK_SIZE = BUILDER.translation("better_experience.configuration.ammo_saver_stack_size")
            .defineInRange("ammo_saver_stack_size", 0, 0, 9999);
        NO_CONSUME_SUMMONER = BUILDER.translation("better_experience.configuration.no_consume_summoner")
            .define("no_consume_summoner", false);
        FORBIDDEN_MAGIC_BOOM_STAFF = BUILDER.translation("better_experience.configuration.forbidden_magic_boom_staff")
            .define("forbidden_magic_boom_staff", false);

        BUILDER.pop();
        BUILDER.push("Player");

        FILL_LIFE_ON_RESPAWN = BUILDER.translation("better_experience.configuration.fill_life_on_respawn")
            .define("fill_life_on_respawn", false);
        AUTO_SAVE_MONEY = BUILDER.translation("better_experience.configuration.auto_save_money")
            .define("auto_save_money", true);
        QUICK_JEI_FETCH = BUILDER.translation("better_experience.configuration.quick_jei_fetch")
            .define("quick_jei_fetch", true);
        BUILDER.pop();
        BUILDER.push("World");

        STONE_SAPLING_TREE_NO_STRICT = BUILDER.translation("better_experience.configuration.stone_sapling_tree_no_strict")
            .define("stone_sapling_tree_no_strict", false);
        HERB_GROWTH_NO_STRICT = BUILDER.translation("better_experience.configuration.herb_growth_no_strict")
            .define("herb_growth_no_strict", false);
        VALID_BONEMEAL_TARGET = BUILDER.translation("better_experience.configuration.valid_bonemeal_target")
            .define("valid_bonemeal_target", true);

        BUILDER.pop();
        BUILDER.push("Entity");

        RARE_DROP_PITY = BUILDER.translation("better_experience.configuration.rare_drop_pity")
            .define("rare_drop_pity", false);

        NO_NATURAL_MONSTERS_DURING_BOSS = BUILDER.translation("better_experience.configuration.no_natural_monsters_during_boss")
            .define("no_natural_monsters_during_boss", false);
        BOSS_EXCHANGE = BUILDER.translation("better_experience.configuration.boss_exchange")
            .define("boss_exchange", true);
        BOSS_BAG_SHOP = BUILDER.translation("better_experience.configuration.boss_bag_shop")
            .define("boss_bag_shop", true);

        BUILDER.pop();

        BUILDER.push("AntiRage");
        ANTI_RAGE_MODE = BUILDER.translation("better_experience.configuration.anti_rage_mode")
            .define("anti_rage_mode", false);
        BUILDER.pop();

        BUILDER.push("Machines");
        AUTO_FISH_INTERVAL = BUILDER.translation("better_experience.configuration.auto_fish_interval")
            .defineInRange("auto_fish_interval", 360, 1, 72000);
        AUTO_SELL_INTERVAL = BUILDER.translation("better_experience.configuration.auto_sell_interval")
            .defineInRange("auto_sell_interval", 4, 1, 72000);
        BUILDER.pop();

        SPEC = BUILDER.build();
        return SPEC;
    }

    public static ModConfigSpec SPEC;
}
