package org.confluence.better_experience.intergration.jei;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import org.confluence.lib.common.menu.EitherAmountContainerMenu4x;
import org.confluence.lib.common.recipe.*;
import org.confluence.mod.common.init.ModRecipes;
import org.confluence.mod.common.menu.*;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class ConfluenceCraftingTransfer {
    private static final int WIDTH = 4;
    private static final int SIZE = WIDTH * WIDTH;

    private ConfluenceCraftingTransfer() {
    }

    private static @Nullable RecipeType<?> recipeType(AbstractContainerMenu menu) {
        return switch (menu) {
            case HeavyWorkBenchMenu ignored -> ModRecipes.HEAVY_WORK_BENCH_TYPE.get();
            case HardmodeAnvilMenu ignored -> ModRecipes.HARDMODE_ANVIL_TYPE.get();
            case LoomMenu ignored -> ModRecipes.LOOM_TYPE.get();
            case SawmillMenu ignored -> ModRecipes.SAWMILL_TYPE.get();
            case SolidifierMenu ignored -> ModRecipes.SOLIDIFIER_TYPE.get();
            default -> null;
        };
    }

    public static boolean supportsMenu(AbstractContainerMenu menu) {
        return recipeType(menu) != null;
    }

    static boolean supports(AbstractContainerMenu menu, Recipe<?> recipe) {
        if (menu instanceof HeavyWorkBenchMenu && recipe instanceof CraftingRecipe) {
            return recipe.getClass() == ShapedRecipe.class || recipe.getClass() == ShapelessRecipe.class;
        }
        return recipe instanceof EitherAmountRecipe4x<?> && recipe.getType() == recipeType(menu);
    }

    static @Nullable NearbyRecipeTransfer.Target target(ServerPlayer player, AbstractContainerMenu menu, Recipe<?> recipe) {
        if (!(menu instanceof EitherAmountContainerMenu4x<?, ?, ?, ?> crafting)
            || !(crafting.getContainer() instanceof MenuRecipeInput grid)) return null;

        int width = switch (recipe) {
            case ShapedRecipe shaped -> shaped.getWidth();
            case EitherAmountRecipe4x<?> counted ->
                counted.either.map(pattern -> pattern.width(), ingredients -> WIDTH);
            default -> WIDTH;
        };
        var requirements = NearbyRecipeTransfer.layout(recipe.getIngredients(), width, WIDTH, AmountIngredient::getAmount);
        if (requirements.isEmpty() || !NearbyRecipeTransfer.enabledOutput(player, recipe.getResultItem(player.registryAccess())))
            return null;

        MenuRecipeInput check = grid instanceof EnvironmentRecipeInput environment
            ? new EnvironmentRecipeInput(menu, SIZE, environment.getAccess())
            : new MenuRecipeInput(menu, SIZE);
        return new NearbyRecipeTransfer.Target(SIZE, requirements, items -> {
            setGrid(check, items);
            return matches(player, recipe, check);
        }, items -> {
            setGrid(grid, items);
            grid.setChanged();
        });
    }

    @SuppressWarnings("unchecked")
    private static boolean matches(ServerPlayer player, Recipe<?> recipe, MenuRecipeInput input) {
        return switch (recipe) {
            case CraftingRecipe crafting -> crafting.matches(input.asCraftingInput(true), player.level());
            case EnvironmentEitherAmountRecipe4x environment -> input instanceof EnvironmentRecipeInput env
                && environment.matches(env, player.level());
            case EitherAmountRecipe4x<?> counted ->
                ((EitherAmountRecipe4x<MenuRecipeInput>) counted).matches(input, player.level());
            default -> false;
        };
    }

    private static void setGrid(MenuRecipeInput grid, List<ItemStack> items) {
        for (int i = 0; i < items.size(); i++) grid.getItems().set(i, items.get(i));
    }
}
