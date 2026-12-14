package com.github.edg_thexu.better_experience.intergration.jei;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.module.worldoptions.WoodenArrowRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;

final class WoodenArrowCategory implements IRecipeCategory<WoodenArrowRecipe> {
    static final RecipeType<WoodenArrowRecipe> TYPE =
        RecipeType.create(Better_experience.MODID, "wooden_arrow", WoodenArrowRecipe.class);

    private final IDrawable icon;
    private final IDrawable arrow;

    WoodenArrowCategory(IGuiHelper guiHelper) {
        icon = guiHelper.createDrawableItemLike(Blocks.FLETCHING_TABLE);
        arrow = guiHelper.getRecipeArrow();
    }

    @Override
    public RecipeType<WoodenArrowRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(Blocks.FLETCHING_TABLE.getDescriptionId());
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return 122;
    }

    @Override
    public int getHeight() {
        return 28;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, WoodenArrowRecipe recipe, IFocusGroup focuses) {
        builder.addInputSlot(3, 6).setStandardSlotBackground().addItemStack(new ItemStack(Items.FEATHER));
        builder.addInputSlot(25, 6).setStandardSlotBackground().addItemStack(new ItemStack(Items.STICK, recipe.sticks()));
        builder.addInputSlot(47, 6).setStandardSlotBackground().addItemStack(new ItemStack(Items.FLINT));
        builder.addOutputSlot(98, 6).setOutputSlotBackground().addItemStack(new ItemStack(Items.ARROW, recipe.arrows()));
    }

    @Override
    public void draw(WoodenArrowRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, 69, 6);
    }
}
