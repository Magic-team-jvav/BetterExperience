package org.confluence.better_experience.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.module.worldoptions.ExpandedStacking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(ItemStack.class)
public abstract class ItemStackLimitMixin {
    @ModifyArg(method = "lambda$static$3", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/util/ExtraCodecs;intRange(II)Lcom/mojang/serialization/Codec;"), index = 1)
    private static int betterExperience$saveLargeStacks(int max) {
        // 关闭功能后仍需读写存档里已有的大堆叠。
        return Math.max(max, ExpandedStacking.MAX_COUNT);
    }

    @ModifyReturnValue(method = "getMaxStackSize", at = @At("RETURN"))
    private int betterExperience$stackLimit(int original) {
        return ExpandedStacking.limit((ItemStack) (Object) this, original);
    }
}
