package org.confluence.better_experience.mixin.integration.confluence;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.level.Level;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.block.functional.crafting.BaseCauldronBlock$BEntity", remap = false)
public abstract class CookingPotMixin {
    // 大锅和烹饪锅共用进度比较，热源、容器与配方仍由汇流检查。
    @ModifyExpressionValue(method = "serverTick", at = @At(value = "FIELD",
        target = "Lorg/confluence/mod/common/block/functional/crafting/BaseCauldronBlock$BEntity;cookingTotalTime:I",
        opcode = Opcodes.GETFIELD), require = 1)
    private static int betterExperience$instantCooking(int cookingTime, @Local(argsOnly = true) Level level) {
        return WorldOptions.enabled(level, WorldOptions.Feature.INSTANT_SMELTING) ? 1 : cookingTime;
    }
}
