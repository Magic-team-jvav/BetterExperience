package org.confluence.better_experience.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import org.confluence.better_experience.module.worldoptions.ConvenienceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

// 只限制本模组保留的两个配方分组，其他数据包配方沿用自身规则。
@Mixin({ShapedRecipe.class, ShapelessRecipe.class})
public abstract class OptionalRecipeMixin {
    @ModifyReturnValue(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z", at = @At("RETURN"))
    private boolean betterExperience$enabledRecipe(boolean original, CraftingInput input, Level level) {
        return original && ConvenienceRules.recipeEnabled(((CraftingRecipe) this).getGroup(), level);
    }
}
