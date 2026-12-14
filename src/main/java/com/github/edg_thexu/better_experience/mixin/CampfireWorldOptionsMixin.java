package com.github.edg_thexu.better_experience.mixin;

import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.CampfireBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CampfireBlockEntity.class)
public abstract class CampfireWorldOptionsMixin {
    @Unique
    private static final int[] betterExperience$instantCookTimes = {1, 1, 1, 1};

    // 只替换点燃时的进度比较，避免改动已保存的烹饪时间。
    @ModifyExpressionValue(method = "cookTick", at = @At(value = "FIELD",
        target = "Lnet/minecraft/world/level/block/entity/CampfireBlockEntity;cookingTime:[I"))
    private static int[] betterExperience$instantCooking(int[] cookingTimes, @Local(argsOnly = true) Level level) {
        return WorldOptions.enabled(level, WorldOptions.Feature.INSTANT_SMELTING)
            ? betterExperience$instantCookTimes : cookingTimes;
    }
}
