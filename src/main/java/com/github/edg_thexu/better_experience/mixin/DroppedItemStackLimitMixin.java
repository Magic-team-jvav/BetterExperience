package com.github.edg_thexu.better_experience.mixin;

import com.github.edg_thexu.better_experience.module.worldoptions.ExpandedStacking;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemEntity.class)
public abstract class DroppedItemStackLimitMixin {
    @Shadow
    public abstract ItemStack getItem();

    @WrapOperation(method = "mergeWithNeighbours", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;"))
    private AABB betterExperience$searchNearbyPiles(AABB box, double x, double y, double z, Operation<AABB> inflate) {
        if (!ExpandedStacking.usesLargeGroundPiles(getItem())) return inflate.call(box, x, y, z);
        return inflate.call(box, Math.max(3.0, x), Math.max(1.5, y), Math.max(3.0, z));
    }

    @Inject(method = "areMergable", at = @At("HEAD"), cancellable = true)
    private static void betterExperience$allowPartialMerge(ItemStack first, ItemStack second, CallbackInfoReturnable<Boolean> cir) {
        if (ExpandedStacking.usesLargeGroundPiles(first) && ItemStack.isSameItemSameTags(first, second)) {
            // 两堆总数超限时，仍允许填满较大的一堆。
            cir.setReturnValue(Math.max(first.getCount(), second.getCount()) < first.getMaxStackSize());
        }
    }

    @WrapOperation(
        method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;merge(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;I)Lnet/minecraft/world/item/ItemStack;")
    )
    private static ItemStack betterExperience$useExpandedMergeLimit(ItemStack destination, ItemStack source, int limit, Operation<ItemStack> merge) {
        if (ExpandedStacking.usesLargeGroundPiles(destination)) limit = Math.max(limit, destination.getMaxStackSize());
        return merge.call(destination, source, limit);
    }

    @Inject(
        method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;)V",
        at = @At("RETURN")
    )
    private static void betterExperience$syncRemainder(ItemEntity destination, ItemStack destinationStack, ItemEntity source, ItemStack sourceStack, CallbackInfo ci) {
        if (!sourceStack.isEmpty() && ExpandedStacking.usesLargeGroundPiles(destinationStack)) {
            source.setItem(sourceStack.copy());
        }
    }
}
