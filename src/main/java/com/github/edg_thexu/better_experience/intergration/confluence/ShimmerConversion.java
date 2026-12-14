package com.github.edg_thexu.better_experience.intergration.confluence;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import org.confluence.mod.common.ModCommonConfigs;
import org.confluence.mod.common.init.ModRecipes;
import org.confluence.mod.common.recipe.ShimmerDecompositionInputs;
import org.confluence.mod.util.ModUtils;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.wrapper.world.item.crafting.PortSingleRecipeInput;

import java.util.ArrayList;
import java.util.List;

public final class ShimmerConversion {
    private ShimmerConversion() {
    }

    public static @Nullable Plan find(Player player, ItemStack input) {
        var level = player.level();
        var manager = level.getRecipeManager();
        var recipes = manager.getRecipesFor(ModRecipes.ITEM_TRANSMUTATION_TYPE.get(), new PortSingleRecipeInput(input), level);
        if (!recipes.isEmpty()) {
            var recipe = recipes.get(0);
            if (!recipe.isValid() || recipe.shrink() <= 0 || input.getCount() < recipe.shrink()) return null;
            List<ItemStack> outputs = new ArrayList<>();
            List<ItemStack> single = new ArrayList<>();
            int batches = input.getCount() / recipe.shrink();
            for (ItemStack target : recipe.target()) {
                addOutput(single, target, 1);
                addOutput(outputs, target, batches);
            }
            return outputs.isEmpty() ? null : new Plan(new Result(recipe.shrink(), single), new Result(batches * recipe.shrink(), outputs));
        }

        if (!ModCommonConfigs.SHIMMER_DECOMPOSE.get() || input.getDamageValue() != 0) return null;
        for (var holder : manager.getRecipes()) {
            var recipe = holder;
            if (recipe.isSpecial() || recipe.isIncomplete() || recipe instanceof AbstractCookingRecipe) continue;
            var crafted = recipe.getResultItem(level.registryAccess());
            if (crafted.isEmpty() || !ItemStack.isSameItem(input, crafted) || input.getCount() < crafted.getCount())
                continue;
            List<ItemStack> outputs = new ArrayList<>();
            List<ItemStack> single = new ArrayList<>();
            int batches = input.getCount() / crafted.getCount();
            for (int batch = 0; batch < batches; batch++) {
                for (var ingredient : recipe.getIngredients()) {
                    var ingredientStack = ShimmerDecompositionInputs.choose(ingredient.getItems(), ModUtils.isHardmode(),
                        level.random, ModCommonConfigs.SHIMMER_DECOMPOSE_FIRST_TAG_ITEM.get());
                    if (ingredientStack != null && !ingredientStack.isEmpty() && !ingredientStack.getItem().hasCraftingRemainingItem(ingredientStack)) {
                        if (batch == 0) addOutput(single, ingredientStack, 1);
                        addOutput(outputs, ingredientStack, 1);
                    }
                }
            }
            if (!single.isEmpty()) {
                return new Plan(new Result(crafted.getCount(), single), new Result(batches * crafted.getCount(), outputs));
            }
        }
        return null;
    }

    private static void addOutput(List<ItemStack> outputs, ItemStack item, int batches) {
        if (item.isEmpty()) return;
        long remaining = (long) item.getCount() * batches;
        int limit = item.getMaxStackSize();
        for (ItemStack stack : outputs) {
            if (stack.getCount() >= limit || !ItemStack.isSameItemSameTags(stack, item)) continue;
            int moved = (int) Math.min(remaining, limit - stack.getCount());
            stack.grow(moved);
            remaining -= moved;
            if (remaining == 0) return;
        }
        while (remaining > 0) {
            int count = (int) Math.min(remaining, limit);
            outputs.add(item.copyWithCount(count));
            remaining -= count;
        }
    }

    public record Plan(Result single, Result all) {
    }

    public record Result(int cost, List<ItemStack> outputs) {
    }
}
