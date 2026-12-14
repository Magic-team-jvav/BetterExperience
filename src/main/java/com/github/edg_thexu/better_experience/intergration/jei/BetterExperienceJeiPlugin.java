package com.github.edg_thexu.better_experience.intergration.jei;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.client.gui.container.AutoFishScreen;
import com.github.edg_thexu.better_experience.client.gui.container.WoodenArrowScreen;
import com.github.edg_thexu.better_experience.init.ModAttachments;
import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.github.edg_thexu.better_experience.module.worldoptions.WoodenArrowRecipe;
import com.github.edg_thexu.better_experience.networks.c2s.SearchJeiIngredientsPacketC2S;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Blocks;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.network.PortPacketDistributor;

import java.util.List;
import java.util.Optional;

@JeiPlugin
public final class BetterExperienceJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return Better_experience.space("nearby_recipe_transfer");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!OptionalMod.CONFLUENCE.isLoaded()) {
            registration.addRecipeCategories(new WoodenArrowCategory(registration.getJeiHelpers().getGuiHelper()));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (OptionalMod.CONFLUENCE.isLoaded() || level == null) return;
        var holder = level.getRecipeManager().byKey(WoodenArrowRecipe.ID).orElse(null);
        if (holder != null && holder instanceof WoodenArrowRecipe recipe) {
            registration.addRecipes(WoodenArrowCategory.TYPE, List.of(recipe));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!OptionalMod.CONFLUENCE.isLoaded()) {
            registration.addRecipeCatalyst(new net.minecraft.world.item.ItemStack(Blocks.FLETCHING_TABLE), WoodenArrowCategory.TYPE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(AutoFishScreen.class, new FishingFilterGhostHandler());
        registration.addGuiContainerHandler(AutoFishScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(AutoFishScreen screen) {
                return screen.extraAreas();
            }
        });
        if (!OptionalMod.CONFLUENCE.isLoaded()) {
            registration.addRecipeClickArea(WoodenArrowScreen.class, 95, 45, 24, 20, WoodenArrowCategory.TYPE);
        }
    }

    private static final class FishingFilterGhostHandler implements IGhostIngredientHandler<AutoFishScreen> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(AutoFishScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
            var area = screen.exclusionDropArea();
            var stack = ingredient.getItemStack().orElse(null);
            if (area == null || stack == null || stack.isEmpty()) return List.of();
            return List.of(new Target<>() {
                @Override
                public Rect2i getArea() {
                    return area;
                }

                @Override
                public void accept(I ignored) {
                    screen.excludeDraggedItem(stack);
                }
            });
        }

        @Override
        public void onComplete() {
        }
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        var helper = registration.getTransferHelper();
        var info = helper.createBasicRecipeTransferInfo(CraftingMenu.class, MenuType.CRAFTING,
            RecipeTypes.CRAFTING, 1, 9, 10, 36);
        registration.addRecipeTransferHandler(withNearbyTransfer(helper.createUnregisteredRecipeTransferHandler(info)),
            RecipeTypes.CRAFTING);
    }

    public static <C extends AbstractContainerMenu, R> IRecipeTransferHandler<C, R> withNearbyTransfer(IRecipeTransferHandler<C, R> standard) {
        return new NearbyTransferHandler<>(standard);
    }

    private record NearbyTransferHandler<C extends AbstractContainerMenu, R>(IRecipeTransferHandler<C, R> standard)
        implements IRecipeTransferHandler<C, R> {

        @Override
        public Class<? extends C> getContainerClass() {
            return standard.getContainerClass();
        }

        @Override
        public Optional<MenuType<C>> getMenuType() {
            return standard.getMenuType();
        }

        @Override
        public RecipeType<R> getRecipeType() {
            return standard.getRecipeType();
        }

        @Override
        public @Nullable IRecipeTransferError transferRecipe(C menu, R recipe, IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
            if (!(recipe instanceof Recipe<?> holder) || !canFetch(menu, player, holder)) {
                return standard.transferRecipe(menu, recipe, slots, player, maxTransfer, doTransfer);
            }
            if (!doTransfer) return NearbyTooltip.INSTANCE;
            PortPacketDistributor.sendToServer(new SearchJeiIngredientsPacketC2S(menu.containerId, holder.getId(), maxTransfer));
            return null;
        }

        private static boolean canFetch(AbstractContainerMenu menu, Player player, Recipe<?> recipe) {
            return player.getData(ModAttachments.TEMP_DATA).nearbyRecipeTransfer()
                && NearbyRecipeTransfer.supports(menu, recipe);
        }
    }

    private enum NearbyTooltip implements IRecipeTransferError {
        INSTANCE;

        @Override
        public Type getType() {
            return Type.COSMETIC;
        }

        @Override
        public int getButtonHighlightColor() {
            return 0;
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip) {
            tooltip.add(Component.translatable("jei.tooltip.transfer"));
            tooltip.add(Component.translatable("better_experience.jei.nearby_transfer.tooltip"));
        }
    }
}
