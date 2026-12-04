package org.confluence.better_experience.intergration.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.gui.container.WoodenArrowScreen;
import org.confluence.better_experience.init.ModAttachments;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.module.worldoptions.WoodenArrowRecipe;
import org.confluence.better_experience.networks.c2s.SearchJeiIngredientsPacketC2S;
import org.jetbrains.annotations.Nullable;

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
        if (holder != null && holder.value() instanceof WoodenArrowRecipe recipe) {
            registration.addRecipes(WoodenArrowCategory.TYPE, List.of(recipe));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!OptionalMod.CONFLUENCE.isLoaded()) {
            registration.addRecipeCatalysts(WoodenArrowCategory.TYPE, Blocks.FLETCHING_TABLE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        if (!OptionalMod.CONFLUENCE.isLoaded()) {
            registration.addRecipeClickArea(WoodenArrowScreen.class, 95, 45, 24, 20, WoodenArrowCategory.TYPE);
        }
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        var helper = registration.getTransferHelper();
        var info = helper.createBasicRecipeTransferInfo(CraftingMenu.class, MenuType.CRAFTING,
            RecipeTypes.CRAFTING, 1, 9, 10, 36);
        registration.addRecipeTransferHandler(new WorkbenchTransfer(helper.createUnregisteredRecipeTransferHandler(info)),
            RecipeTypes.CRAFTING);
    }

    private record WorkbenchTransfer(IRecipeTransferHandler<CraftingMenu, RecipeHolder<CraftingRecipe>> standard)
        implements IRecipeTransferHandler<CraftingMenu, RecipeHolder<CraftingRecipe>> {
        @Override
        public Class<CraftingMenu> getContainerClass() {
            return CraftingMenu.class;
        }

        @Override
        public Optional<MenuType<CraftingMenu>> getMenuType() {
            return Optional.of(MenuType.CRAFTING);
        }

        @Override
        public RecipeType<RecipeHolder<CraftingRecipe>> getRecipeType() {
            return RecipeTypes.CRAFTING;
        }

        @Override
        public @Nullable IRecipeTransferError transferRecipe(CraftingMenu menu, RecipeHolder<CraftingRecipe> recipe,
                                                             IRecipeSlotsView slots, Player player,
                                                             boolean maxTransfer, boolean doTransfer) {
            if (!player.getData(ModAttachments.TEMP_DATA).nearbyRecipeTransfer()
                || !NearbyRecipeTransfer.supports(recipe.value())) {
                return standard.transferRecipe(menu, recipe, slots, player, maxTransfer, doTransfer);
            }

            var preview = standard.transferRecipe(menu, recipe, slots, player, maxTransfer, false);
            if (preview == null || preview.getType().allowsTransfer) {
                return doTransfer ? standard.transferRecipe(menu, recipe, slots, player, maxTransfer, true)
                    : NearbyTooltip.INSTANCE;
            }
            if (preview.getType() == IRecipeTransferError.Type.INTERNAL) return preview;
            if (doTransfer) {
                PacketDistributor.sendToServer(new SearchJeiIngredientsPacketC2S(menu.containerId, recipe.id()));
                return null;
            }
            return NearbyTooltip.INSTANCE;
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
            tooltip.add(Component.translatable("better_experience.jei.nearby_transfer.limit"));
        }
    }
}
