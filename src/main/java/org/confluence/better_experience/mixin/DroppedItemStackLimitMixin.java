package org.confluence.better_experience.mixin;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.module.worldoptions.ExpandedStacking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(ItemEntity.class)
public abstract class DroppedItemStackLimitMixin {
    @Shadow
    public abstract ItemStack getItem();

    @ModifyArgs(method = "mergeWithNeighbours", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;inflate(DDD)Lnet/minecraft/world/phys/AABB;"))
    private void betterExperience$searchNearbyPiles(Args args) {
        if (!ExpandedStacking.usesLargeGroundPiles(getItem())) return;
        args.set(0, Math.max(3.0, args.<Double>get(0)));
        args.set(1, Math.max(1.5, args.<Double>get(1)));
        args.set(2, Math.max(3.0, args.<Double>get(2)));
    }

    @Inject(method = "areMergable", at = @At("HEAD"), cancellable = true)
    private static void betterExperience$allowPartialMerge(ItemStack first, ItemStack second, CallbackInfoReturnable<Boolean> cir) {
        if (ExpandedStacking.usesLargeGroundPiles(first) && ItemStack.isSameItemSameComponents(first, second)) {
            // 两堆总数超限时，仍允许填满较大的一堆。
            cir.setReturnValue(Math.max(first.getCount(), second.getCount()) < first.getMaxStackSize());
        }
    }

    @ModifyArgs(
        method = "merge(Lnet/minecraft/world/entity/item/ItemEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/item/ItemEntity;merge(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;I)Lnet/minecraft/world/item/ItemStack;")
    )
    private static void betterExperience$useExpandedMergeLimit(Args args) {
        ItemStack destination = args.get(0);
        if (!ExpandedStacking.usesLargeGroundPiles(destination)) return;
        int vanillaLimit = args.get(2);
        args.set(2, Math.max(vanillaLimit, destination.getMaxStackSize()));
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
