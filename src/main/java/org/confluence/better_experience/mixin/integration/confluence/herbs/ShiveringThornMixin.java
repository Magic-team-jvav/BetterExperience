package org.confluence.better_experience.mixin.integration.confluence.herbs;

import org.confluence.better_experience.config.CommonConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.block.natural.herbs.ShiveringThorn")
public class ShiveringThornMixin {

    @Inject(method = "canBloom", at = @At("HEAD"), cancellable = true)
    private void canBloom(CallbackInfoReturnable<Boolean> cir) {
        if (CommonConfig.HERB_GROWTH_NO_STRICT.get()) {
            cir.setReturnValue(true);
            cir.cancel();
        }
    }
}
