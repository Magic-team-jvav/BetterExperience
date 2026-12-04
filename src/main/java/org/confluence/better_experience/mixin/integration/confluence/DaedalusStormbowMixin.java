package org.confluence.better_experience.mixin.integration.confluence;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.module.ammochain.AmmoChainManager;
import org.confluence.mod.api.IGeneration;
import org.confluence.mod.common.item.bow.DaedalusStormbow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.function.Supplier;

@Mixin(value = DaedalusStormbow.class, remap = false)
public abstract class DaedalusStormbowMixin {
    @WrapOperation(method = "onUseTick", at = @At(value = "INVOKE",
        target = "Lorg/confluence/mod/api/IGeneration;genProjectile(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;FLjava/util/function/Supplier;)I"))
    private int betterExperience$trackVolley(IGeneration generation, LivingEntity shooter, ItemStack weapon, float velocity,
                                             Supplier<? extends Projectile> supplier, Operation<Integer> original, @Share("volleyFired") LocalBooleanRef volleyFired) {
        int shots = original.call(generation, shooter, weapon, velocity, supplier);
        if (shots > 0) volleyFired.set(true);
        return shots;
    }

    @WrapOperation(method = "onUseTick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V", remap = true))
    private void betterExperience$finishVolley(ItemStack ammo, int count, Operation<Void> original,
                                               @Local(argsOnly = true) LivingEntity shooter, @Local(argsOnly = true) ItemStack weapon,
                                               @Share("volleyFired") LocalBooleanRef volleyFired) {
        ItemStack sample = volleyFired.get() ? ammo.copyWithCount(1) : ItemStack.EMPTY;
        original.call(ammo, count);
        if (shooter instanceof Player player && !sample.isEmpty()) {
            AmmoChainManager.shot(player, weapon, sample);
        }
    }
}
