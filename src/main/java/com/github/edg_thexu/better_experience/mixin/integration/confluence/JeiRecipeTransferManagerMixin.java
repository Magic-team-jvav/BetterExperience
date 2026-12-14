package com.github.edg_thexu.better_experience.mixin.integration.confluence;

import com.github.edg_thexu.better_experience.intergration.jei.BetterExperienceJeiPlugin;
import com.github.edg_thexu.better_experience.intergration.jei.ConfluenceCraftingTransfer;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import net.minecraft.world.inventory.AbstractContainerMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

@Mixin(value = mezz.jei.library.recipes.RecipeTransferManager.class, remap = false)
public abstract class JeiRecipeTransferManagerMixin {
    @Inject(method = "getRecipeTransferHandler", at = @At("RETURN"), cancellable = true, remap = false)
    private <C extends AbstractContainerMenu, R> void betterExperience$addNearbyTransfer(C menu, IRecipeCategory<R> category, CallbackInfoReturnable<Optional<IRecipeTransferHandler<C, R>>> cir) {
        if (ConfluenceCraftingTransfer.supportsMenu(menu) && cir.getReturnValue().isPresent()) {
            cir.setReturnValue(cir.getReturnValue().map(BetterExperienceJeiPlugin::withNearbyTransfer));
        }
    }
}
