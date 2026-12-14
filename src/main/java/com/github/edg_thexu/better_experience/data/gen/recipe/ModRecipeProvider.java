package com.github.edg_thexu.better_experience.data.gen.recipe;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.data.gen.tag.ModItemTagsProvider;
import com.github.edg_thexu.better_experience.init.ModBlocks;
import com.github.edg_thexu.better_experience.init.ModItems;
import com.github.edg_thexu.better_experience.module.worldoptions.ConvenienceRules;
import com.github.edg_thexu.better_experience.module.worldoptions.WoodenArrowRecipe;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.common.crafting.ConditionalRecipe;
import net.minecraftforge.common.crafting.conditions.ModLoadedCondition;
import net.minecraftforge.common.crafting.conditions.NotCondition;

import java.util.function.Consumer;

public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(PackOutput output) {
        super(output);
    }

    @Override
    protected void buildRecipes(Consumer<FinishedRecipe> output) {
        var confluence = new ModLoadedCondition("confluence");
        ConditionalRecipe.builder().addCondition(confluence).addRecipe(c ->
                ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.BOTTLED_SHIP.get())
                    .requires(Items.GLASS_BOTTLE).requires(Items.OAK_BOAT).unlockedBy("has_glass_bottle", has(Items.GLASS_BOTTLE)).save(c))
            .generateAdvancement().build(output, ModItems.BOTTLED_SHIP.getId());
        ConditionalRecipe.builder().addCondition(confluence).addRecipe(c ->
                ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.BOSS_EXCHANGE.get())
                    .pattern("pgp").pattern("scs").pattern("sss").define('p', ModItemTagsProvider.PLATINUM_INGOT)
                    .define('g', Items.GOLD_INGOT).define('s', Items.STONE_BRICKS).define('c', Items.CHEST)
                    .unlockedBy("has_chest", has(Items.CHEST)).save(c))
            .generateAdvancement().build(output, ModBlocks.BOSS_EXCHANGE.getId());
        ConditionalRecipe.builder().addCondition(confluence).addRecipe(c ->
                ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.BOSS_BAG_SHOP.get())
                    .pattern("ggg").pattern("bcb").pattern("bbb").define('g', Items.GOLD_INGOT)
                    .define('b', Items.POLISHED_BLACKSTONE_BRICKS).define('c', Items.CHEST)
                    .unlockedBy("has_chest", has(Items.CHEST)).save(c))
            .generateAdvancement().build(output, ModBlocks.BOSS_BAG_SHOP.getId());
        linkedRecipe(output, "shimmer_ship", "item_transmutation", json -> {
            json.add("source", Ingredient.of(ModItems.BOTTLED_SHIP.get()).toJson());
            JsonArray targets = new JsonArray();
            targets.add(result(ModItems.SHIMMER_SHIP.get()));
            json.add("target", targets);
        });
        linkedRecipe(output, "heavy_work_bench/magic_boom_staff", "heavy_work_bench", json -> {
            var pattern = new JsonArray();
            for (String row : new String[]{"  ab", "  ca", " c  ", "c   "}) pattern.add(row);
            json.add("pattern", pattern);
            var key = new JsonObject();
            key.add("a", amount(Ingredient.of(ModItemTagsProvider.JUNGLE_SPORE), 3));
            key.add("b", Ingredient.of(ModItemTagsProvider.RUBY).toJson());
            key.add("c", amount(Ingredient.of(ItemTags.PLANKS), 6));
            json.add("key", key);
            json.add("result", result(ModItems.MAGIC_BOOM_STAFF.get()));
        });
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.AMMO_CHAIN.get())
            .pattern("ici").pattern("ala").pattern("ici")
            .define('i', Items.IRON_INGOT).define('c', Items.CHAIN).define('a', Items.ARROW).define('l', Items.LEATHER)
            .unlockedBy("has_chain", has(Items.CHAIN)).save(output);
        staffRecipes(output, ModItems.SPACE_STAFF.get(), Items.ENDER_PEARL, Ingredient.of(ModItemTagsProvider.LENS), Ingredient.of(ModItemTagsProvider.PLATINUM_INGOT));
        staffRecipes(output, ModItems.FLUID_STAFF.get(), Items.BUCKET, Ingredient.of(Items.BUCKET), Ingredient.of(ModItemTagsProvider.PLATINUM_INGOT));
        staffRecipes(output, ModItems.VOID_STAFF.get(), Items.ENDER_CHEST, Ingredient.of(Items.ENDER_CHEST), Ingredient.of(ModItemTagsProvider.HELLSTONE_INGOT));
        ConditionalRecipe.builder()
            .addCondition(confluence).addRecipe(c -> staff(ModItems.MAGIC_BOOM_STAFF.get(), Ingredient.of(ModItemTagsProvider.DEMONITE_INGOT), Ingredient.of(Items.STICK)).save(c))
            .addCondition(new NotCondition(confluence)).addRecipe(c -> staff(ModItems.MAGIC_BOOM_STAFF.get(), Ingredient.of(Items.BLAZE_ROD), Ingredient.of(Items.IRON_INGOT)).save(c))
            .generateAdvancement().build(output, ModItems.MAGIC_BOOM_STAFF.getId());
        ConditionalRecipe.builder()
            .addCondition(confluence).addRecipe(c -> starStaff(Ingredient.of(ModItemTagsProvider.FALLING_STAR)).save(c))
            .addCondition(new NotCondition(confluence)).addRecipe(c -> starStaff(Ingredient.of(Items.NETHER_STAR)).save(c))
            .generateAdvancement().build(output, ModItems.STAR_BOOM_STAFF.getId());
        ConditionalRecipe.builder().addCondition(confluence).addRecipe(c ->
                ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.AUTO_SELL_BLOCK.get())
                    .pattern("ppp").pattern("pcp").pattern("ppp")
                    .define('p', ModItemTagsProvider.PLATINUM_INGOT).define('c', Items.CHEST)
                    .unlockedBy("has_chest", has(Items.CHEST)).save(c))
            .generateAdvancement().build(output, ModBlocks.AUTO_SELL_BLOCK.getId());
        ConditionalRecipe.builder().addCondition(new NotCondition(confluence)).addRecipe(new FinishedRecipe() {
            public void serializeRecipeData(JsonObject json) {
                json.addProperty("sticks", 5);
                json.addProperty("arrows", 20);
            }

            public ResourceLocation getId() {
                return WoodenArrowRecipe.ID;
            }

            public RecipeSerializer<?> getType() {
                return new WoodenArrowRecipe(getId(), 5, 20).getSerializer();
            }

            public JsonObject serializeAdvancement() {
                return null;
            }

            public ResourceLocation getAdvancementId() {
                return null;
            }
        }).build(output, WoodenArrowRecipe.ID);
        ConditionalRecipe.builder()
            .addCondition(confluence).addRecipe(consumer -> machine(Ingredient.of(ModItemTagsProvider.ANGLER_REWARDS)).save(consumer))
            .addCondition(new NotCondition(confluence)).addRecipe(consumer -> machine(Ingredient.of(Items.CONDUIT)).save(consumer))
            .generateAdvancement().build(output, ModBlocks.AUTO_FISH_BLOCK_ITEM.getId());
        ConditionalRecipe.builder()
            .addCondition(confluence).addRecipe(consumer -> bag(Ingredient.of(ModItemTagsProvider.SILK)).save(consumer))
            .addCondition(new NotCondition(confluence)).addRecipe(consumer -> bag(Ingredient.of(Items.LEATHER)).save(consumer))
            .generateAdvancement().build(output, ModItems.POTION_BAG.getId());
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.ENCHANTED_GOLDEN_APPLE)
            .group(ConvenienceRules.APPLE_GROUP).pattern("ggg").pattern("gag").pattern("ggg")
            .define('g', Items.GOLD_BLOCK).define('a', Items.APPLE)
            .unlockedBy("has_gold", has(Items.GOLD_BLOCK)).save(output, Better_experience.space("enchanted_golden_apple"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.LEATHER).group(ConvenienceRules.LEATHER_GROUP)
            .requires(Items.ROTTEN_FLESH, 4).unlockedBy("has_flesh", has(Items.ROTTEN_FLESH))
            .save(output, Better_experience.space("leather_from_rotten_flesh"));
    }

    // 生成时不要求加载汇流，配方解析交由汇流自己的序列化器处理。
    private static void linkedRecipe(Consumer<FinishedRecipe> output, String path, String type, Consumer<JsonObject> writer) {
        var id = Better_experience.space(path);
        output.accept(new FinishedRecipe() {
            @Override
            public ResourceLocation getId() {
                return id;
            }

            @Override
            public RecipeSerializer<?> getType() {
                return BuiltInRegistries.RECIPE_SERIALIZER.get(ResourceLocation.fromNamespaceAndPath("confluence", type));
            }

            @Override
            public JsonObject serializeAdvancement() {
                return null;
            }

            @Override
            public ResourceLocation getAdvancementId() {
                return null;
            }

            @Override
            public void serializeRecipeData(JsonObject json) {
                writer.accept(json);
            }

            @Override
            public JsonObject serializeRecipe() {
                var json = new JsonObject();
                json.addProperty("type", "confluence:" + type);
                var conditions = new JsonArray();
                conditions.add(net.minecraftforge.common.crafting.CraftingHelper.serialize(new ModLoadedCondition("confluence")));
                json.add("conditions", conditions);
                serializeRecipeData(json);
                return json;
            }
        });
    }

    private static JsonObject amount(Ingredient ingredient, int count) {
        var json = new JsonObject();
        json.addProperty("type", "confluence_magic_lib:amount_ingredient");
        json.addProperty("count", count);
        json.add("ingredient", ingredient.toJson());
        return json;
    }

    private static JsonObject result(ItemLike item) {
        var json = new JsonObject();
        json.addProperty("id", BuiltInRegistries.ITEM.getKey(item.asItem()).toString());
        json.addProperty("Count", 1);
        return json;
    }

    private static void staffRecipes(Consumer<FinishedRecipe> output, ItemLike result, ItemLike head, Ingredient linkedHead, Ingredient linkedHandle) {
        var confluence = new ModLoadedCondition("confluence");
        ConditionalRecipe.builder()
            .addCondition(confluence).addRecipe(c -> staff(result, linkedHead, linkedHandle).save(c))
            .addCondition(new NotCondition(confluence)).addRecipe(c -> staff(result, Ingredient.of(head), Ingredient.of(Items.STICK)).save(c))
            .generateAdvancement().build(output, BuiltInRegistries.ITEM.getKey(result.asItem()));
    }

    private static ShapedRecipeBuilder staff(ItemLike result, Ingredient head, Ingredient handle) {
        return ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, result)
            .pattern("  h").pattern(" s ").pattern("s  ").define('h', head).define('s', handle)
            .unlockedBy("has_stick", has(Items.STICK));
    }

    private static ShapelessRecipeBuilder starStaff(Ingredient star) {
        return ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, ModItems.STAR_BOOM_STAFF.get())
            .requires(ModItems.MAGIC_BOOM_STAFF.get()).requires(star)
            .unlockedBy("has_staff", has(ModItems.MAGIC_BOOM_STAFF.get()));
    }

    private static ShapedRecipeBuilder machine(Ingredient center) {
        return ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.AUTO_FISH_BLOCK_ITEM.get())
            .pattern("ggg").pattern("rcr").pattern("iii")
            .define('g', Items.GOLD_INGOT).define('r', Items.REDSTONE).define('c', center).define('i', Items.IRON_INGOT)
            .unlockedBy("has_gold", has(Items.GOLD_INGOT));
    }

    private static ShapedRecipeBuilder bag(Ingredient material) {
        return ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.POTION_BAG.get())
            .pattern("aaa").pattern("a a").pattern("aaa").define('a', material)
            .unlockedBy("has_bottle", has(Items.GLASS_BOTTLE));
    }
}
