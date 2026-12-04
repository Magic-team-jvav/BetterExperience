package org.confluence.better_experience.mixin.integration.confluence;

import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.config.CommonConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Pseudo
@Mixin(targets = "org.confluence.mod.common.item.common.BossSummoningItem")
public class BossSummingItemMixin {

    @Redirect(method = "use", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void useMixin(ItemStack instance, int decrement) {
        if (CommonConfig.NO_CONSUME_SUMMONER.get()) {
            return;
        }
        instance.shrink(decrement);
    }
}
