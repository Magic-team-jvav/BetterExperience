package com.github.edg_thexu.better_experience.mixin;

import com.github.edg_thexu.better_experience.module.worldoptions.ExpandedStacking;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "<init>(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("RETURN"))
    private void loadCount(CompoundTag tag, CallbackInfo ci) {
        if (tag.contains("Count", Tag.TAG_INT)) ((ItemStack) (Object) this).setCount(tag.getInt("Count"));
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void saveCount(CompoundTag tag, CallbackInfoReturnable<CompoundTag> cir) {
        int count = ((ItemStack) (Object) this).getCount();
        if (count > Byte.MAX_VALUE) cir.getReturnValue().putInt("Count", count);
    }

    @ModifyReturnValue(method = "getMaxStackSize", at = @At("RETURN"))
    private int betterExperience$stackLimit(int original) {
        return ExpandedStacking.limit((ItemStack) (Object) this, original);
    }
}
