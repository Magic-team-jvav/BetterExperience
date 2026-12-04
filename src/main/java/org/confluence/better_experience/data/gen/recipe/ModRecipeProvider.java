package org.confluence.better_experience.data.gen.recipe;


import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.conditions.NotCondition;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.data.gen.tag.ModItemTagsProvider;
import org.confluence.better_experience.init.ModBlocks;
import org.confluence.better_experience.init.ModItems;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.module.worldoptions.ConvenienceRules;
import org.confluence.better_experience.module.worldoptions.WoodenArrowRecipe;
import org.confluence.mod.common.data.GamePhase;
import org.confluence.mod.common.init.item.MaterialItems;
import org.confluence.mod.common.recipe.ItemTransmutationRecipe;

import java.util.List;
import java.util.concurrent.CompletableFuture;


public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {
        ModLoadedCondition confluence = new ModLoadedCondition("confluence");
        RecipeOutput standalone = recipeOutput.withConditions(new NotCondition(confluence));
        // 独立制箭台沿用汇流羽毛木箭的材料和产量。
        standalone.accept(WoodenArrowRecipe.ID, new WoodenArrowRecipe(5, 20), null);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.LEATHER)
            .requires(Items.ROTTEN_FLESH, 4).group(ConvenienceRules.LEATHER_GROUP)
            .unlockedBy("has_rotten_flesh", has(Items.ROTTEN_FLESH))
            .save(recipeOutput, Better_experience.space("leather_from_rotten_flesh"));
        ShapedRecipeBuilder.shaped(RecipeCategory.FOOD, Items.ENCHANTED_GOLDEN_APPLE)
            .pattern("ggg").pattern("gag").pattern("ggg")
            .define('g', Items.GOLD_BLOCK).define('a', Items.APPLE).group(ConvenienceRules.APPLE_GROUP)
            .unlockedBy("has_gold_block", has(Items.GOLD_BLOCK))
            .save(recipeOutput, Better_experience.space("enchanted_golden_apple"));

        autoFisher(Ingredient.of(Items.CONDUIT)).unlockedBy("has_conduit", has(Items.CONDUIT)).save(standalone);

        // 联动配方引用汇流物品和配方类型，需要在加载汇流时生成。
        if (OptionalMod.CONFLUENCE.isLoaded()) {
            RecipeOutput confluenceOnly = recipeOutput.withConditions(confluence);
            autoFisher(Ingredient.of(ModItemTagsProvider.ANGLER_REWARDS))
                .unlockedBy("has_angler_reward", has(ModItemTagsProvider.ANGLER_REWARDS))
                .save(confluenceOnly, Better_experience.space("confluence/auto_fish_block"));
            ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.BOTTLED_SHIP)
                .requires(Items.GLASS_BOTTLE).requires(Items.OAK_BOAT)
                .unlockedBy("has_glass_bottle", has(Items.GLASS_BOTTLE)).save(confluenceOnly);
            confluenceOnly.accept(Better_experience.space("shimmer_ship"),
                new ItemTransmutationRecipe(Ingredient.of(ModItems.BOTTLED_SHIP),
                    List.of(ModItems.SHIMMER_SHIP.toStack()), 1,
                    GamePhase.BEFORE_SKELETRON), null);
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.BOSS_EXCHANGE)
                .pattern("pgp").pattern("scs").pattern("sss")
                .define('p', MaterialItems.PLATINUM_INGOT).define('g', Items.GOLD_INGOT)
                .define('s', Items.STONE_BRICKS).define('c', Items.CHEST)
                .unlockedBy("has_platinum_ingot", has(MaterialItems.PLATINUM_INGOT))
                .save(confluenceOnly);
            ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.BOSS_BAG_SHOP)
                .pattern("ggg").pattern("bcb").pattern("bbb")
                .define('g', Items.GOLD_INGOT).define('b', Items.POLISHED_BLACKSTONE_BRICKS).define('c', Items.CHEST)
                .unlockedBy("has_gold_ingot", has(Items.GOLD_INGOT))
                .save(confluenceOnly);
            ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.AUTO_SELL_BLOCK)
                .pattern("aaa")
                .pattern("aba")
                .pattern("aaa")
                .define('a', MaterialItems.PLATINUM_INGOT)
                .define('b', Items.CHEST)
                .unlockedBy("has_platinum_ingot", has(MaterialItems.PLATINUM_INGOT))
                .save(confluenceOnly, "confluence:auto_sell_block");
        }

        staff(standalone, "", ModItems.MAGIC_BOOM_STAFF.get(), Items.BLAZE_ROD, Items.IRON_INGOT);
        starStaff(standalone, "", Items.NETHER_STAR);
        staff(standalone, "", ModItems.SPACE_STAFF.get(), Items.ENDER_PEARL, Items.STICK);
        staff(standalone, "", ModItems.FLUID_STAFF.get(), Items.BUCKET, Items.STICK);
        staff(standalone, "", ModItems.VOID_STAFF.get(), Items.ENDER_CHEST, Items.STICK);
        potionBag(standalone, "", Items.LEATHER);

        if (OptionalMod.CONFLUENCE.isLoaded()) {
            RecipeOutput linked = recipeOutput.withConditions(confluence);
            staff(linked, "confluence/", ModItems.MAGIC_BOOM_STAFF.get(), MaterialItems.DEMONITE_INGOT, Items.STICK);
            starStaff(linked, "confluence/", MaterialItems.FALLING_STAR);
            staff(linked, "confluence/", ModItems.SPACE_STAFF.get(), MaterialItems.LENS, MaterialItems.PLATINUM_INGOT);
            staff(linked, "confluence/", ModItems.FLUID_STAFF.get(), Items.BUCKET, MaterialItems.PLATINUM_INGOT);
            staff(linked, "confluence/", ModItems.VOID_STAFF.get(), Items.ENDER_CHEST, MaterialItems.HELLSTONE_INGOT);
            potionBag(linked, "confluence/", MaterialItems.SILK);
        }

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.AMMO_CHAIN)
            .pattern("ici").pattern("ala").pattern("ici")
            .define('i', Items.IRON_INGOT).define('c', Items.CHAIN)
            .define('a', Items.ARROW).define('l', Items.LEATHER)
            .unlockedBy("has_chain", has(Items.CHAIN)).save(recipeOutput);

    }

    private ShapedRecipeBuilder autoFisher(Ingredient core) {
        return ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.AUTO_FISH_BLOCK)
            .pattern("ggg").pattern("rcr").pattern("iii")
            .define('g', Items.GOLD_INGOT).define('r', Items.REDSTONE)
            .define('c', core).define('i', Items.IRON_INGOT);
    }

    private void staff(RecipeOutput output, String prefix, ItemLike result, ItemLike head, ItemLike handle) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, result)
            .pattern("  h").pattern(" s ").pattern("s  ")
            .define('h', head).define('s', handle)
            .unlockedBy("has_head", has(head)).save(output, Better_experience.space(prefix + getItemName(result)));
    }

    private void starStaff(RecipeOutput output, String prefix, ItemLike star) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, ModItems.STAR_BOOM_STAFF)
            .requires(ModItems.MAGIC_BOOM_STAFF.get()).requires(star)
            .unlockedBy("has_star", has(star)).save(output, Better_experience.space(prefix + "star_boom_staff"));
    }

    private void potionBag(RecipeOutput output, String prefix, ItemLike material) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.POTION_BAG)
            .pattern("aaa").pattern("a a").pattern("aaa")
            .define('a', material)
            .unlockedBy("has_material", has(material)).save(output, Better_experience.space(prefix + "potion_bag"));
    }
}
