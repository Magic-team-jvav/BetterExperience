package org.confluence.better_experience.mixin.integration.confluence;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.block.functional.crafting.EnhancedForgeBlock$BEntity", remap = false)
public abstract class EnhancedForgeMixin {
    // 只调整本次进度比较，配方检查、燃料、出料和经验仍由汇流处理。
    @ModifyExpressionValue(method = "doUpdateProgress", at = @At(value = "FIELD",
        target = "Lorg/confluence/mod/common/block/functional/crafting/EnhancedForgeBlock$BEntity;cookingTotalTime:I",
        opcode = Opcodes.GETFIELD), require = 1)
    private int betterExperience$instantSmelting(int cookTime) {
        var level = ((BlockEntity) (Object) this).getLevel();
        return level != null && WorldOptions.enabled(level, WorldOptions.Feature.INSTANT_SMELTING) ? 1 : cookTime;
    }
}
