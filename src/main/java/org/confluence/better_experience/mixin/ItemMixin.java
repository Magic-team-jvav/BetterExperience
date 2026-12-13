package org.confluence.better_experience.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Item.class)
public class ItemMixin {

    // 附魔资格看槽内数量，高堆叠改写的容量不会影响单件耐久装备。
    @ModifyExpressionValue(method = "isEnchantable", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;getMaxStackSize()I"))
    private int betterExperience$enchantSingleItem(int maxStackSize, @Local(argsOnly = true) ItemStack stack) {
        return stack.getCount() == 1 ? 1 : Math.max(2, maxStackSize);
    }
}
