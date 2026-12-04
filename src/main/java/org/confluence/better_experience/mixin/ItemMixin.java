package org.confluence.better_experience.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.confluence.better_experience.module.faststorage.StorageManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Item.class)
public class ItemMixin {

    // 附魔资格看槽内数量，高堆叠改写的容量不会影响单件耐久装备。
    @ModifyExpressionValue(method = "isEnchantable", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;getMaxStackSize()I"))
    private int betterExperience$enchantSingleItem(int maxStackSize, @Local(argsOnly = true) ItemStack stack) {
        return stack.getCount() == 1 ? 1 : Math.max(2, maxStackSize);
    }

    @Inject(method = "use", at = @At("HEAD"))
    public void useMixin(Level level, Player player, InteractionHand usedHand, CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
        StorageManager.openPiggy(level, player, usedHand);

    }
}
