package com.github.edg_thexu.better_experience.mixin;

import com.github.edg_thexu.better_experience.module.ammochain.AmmoChainManager;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BowItem.class)
public abstract class BowItemMixin {
    // 只有实际生成箭实体才推进队列，取消蓄力不计数。
    @Inject(method = "releaseUsing", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z", shift = At.Shift.AFTER))
    private void afterShot(ItemStack bow, Level level, LivingEntity shooter, int remaining, CallbackInfo ci) {
        if (shooter instanceof Player player) AmmoChainManager.shot(player, bow, player.getProjectile(bow));
    }
}
