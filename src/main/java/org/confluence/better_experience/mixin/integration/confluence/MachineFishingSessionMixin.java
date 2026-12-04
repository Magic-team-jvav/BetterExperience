package org.confluence.better_experience.mixin.integration.confluence;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.mixed.IFishingHook;
import org.confluence.better_experience.module.autofish.MachineFishingSession;
import org.confluence.mod.common.entity.fishing.FishingSession;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = FishingSession.class, remap = false)
public abstract class MachineFishingSessionMixin implements MachineFishingSession {
    @Shadow
    @Final
    @Mutable
    private ItemStack bait;
    @Unique
    private boolean betterExperience$machine;

    @Override
    public void betterExperience$setMachineBait(ItemStack bait) {
        this.bait = bait;
        betterExperience$machine = true;
    }

    @Inject(method = "isValid", at = @At("HEAD"), cancellable = true)
    private void betterExperience$validateMachineHook(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (betterExperience$machine) {
            var hook = player.fishing;
            cir.setReturnValue(hook instanceof IFishingHook simulation && simulation.betterExperience$isSimulation()
                && org.confluence.mod.mixed.IFishingHook.of(hook).confluence$getFishingSession() == (Object) this);
        }
    }
}
