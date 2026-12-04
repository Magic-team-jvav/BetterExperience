package org.confluence.better_experience.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(RespawnAnchorBlock.class)
public abstract class RespawnAnchorMixin {
    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;consume(ILnet/minecraft/world/entity/LivingEntity;)V"))
    private void betterExperience$keepGlowstone(ItemStack stack, int count, LivingEntity player,
                                                Operation<Void> original, @Local(argsOnly = true) Level level) {
        // 由服务端处理耗材并同步结果。
        // 否则客户端预先扣减的数量可能在免耗材时无法纠正。
        if (!level.isClientSide && !WorldOptions.enabled(level, WorldOptions.Feature.FREE_ANCHOR))
            original.call(stack, count, player);
    }
}
