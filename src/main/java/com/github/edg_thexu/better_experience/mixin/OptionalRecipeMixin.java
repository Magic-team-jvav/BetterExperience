package com.github.edg_thexu.better_experience.mixin;

import com.github.edg_thexu.better_experience.module.worldoptions.ConvenienceRules;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 只限制本模组保留的两个配方分组，其他数据包配方沿用自身规则。
@Mixin({ShapedRecipe.class, ShapelessRecipe.class})
public abstract class OptionalRecipeMixin {
    @ModifyReturnValue(method = "matches(Lnet/minecraft/world/inventory/CraftingContainer;Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"))
    private boolean betterExperience$enabledRecipe(boolean original, CraftingContainer input, Level level) {
        return original && ConvenienceRules.recipeEnabled(((CraftingRecipe) this).getGroup(), level);
    }
}
