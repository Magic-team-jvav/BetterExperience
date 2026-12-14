package com.github.edg_thexu.better_experience.mixin;

import com.github.edg_thexu.better_experience.module.worldoptions.ExpandedStacking;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Containers.class)
public abstract class ContainerDropsMixin {
    @WrapOperation(method = "dropItemStack", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;split(I)Lnet/minecraft/world/item/ItemStack;"))
    private static ItemStack betterExperience$dropLargeStack(ItemStack stack, int amount, Operation<ItemStack> split) {
        if (ExpandedStacking.usesLargeGroundPiles(stack)) amount = stack.getMaxStackSize();
        return split.call(stack, amount);
    }
}
