package com.github.edg_thexu.better_experience.mixin;

import com.github.edg_thexu.better_experience.module.worldoptions.ExpandedStacking;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraftforge.items.ItemStackHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ItemStackHandler.class)
public abstract class ItemHandlerStackLimitMixin {
    @ModifyReturnValue(method = "getSlotLimit", at = @At("RETURN"), remap = false)
    private int betterExperience$handlerLimit(int original) {
        return ExpandedStacking.enabled() ? Math.max(original, ExpandedStacking.MAX_COUNT) : original;
    }
}
