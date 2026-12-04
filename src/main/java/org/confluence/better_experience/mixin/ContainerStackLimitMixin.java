package org.confluence.better_experience.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.Container;
import org.confluence.better_experience.module.worldoptions.ExpandedStacking;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Container.class)
public interface ContainerStackLimitMixin {
    @ModifyReturnValue(method = "getMaxStackSize()I", at = @At("RETURN"))
    private int betterExperience$containerLimit(int original) {
        return ExpandedStacking.enabled() ? Math.max(original, ExpandedStacking.MAX_COUNT) : original;
    }
}
