package org.confluence.better_experience.mixin.integration.confluence;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.intergration.confluence.ConfluenceGunSupport;
import org.confluence.better_experience.module.ammochain.AmmoChainManager;
import org.confluence.mod.util.ModGunUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ModGunUtils.class, remap = false)
public abstract class AmmoChainGunAmmoMixin {
    @ModifyReturnValue(method = "getAmmo", at = @At("RETURN"))
    private static ItemStack betterExperience$chooseAmmo(ItemStack original, Player player, ItemStack weapon) {
        if (!ConfluenceGunSupport.isGun(weapon)) return original;
        return AmmoChainManager.projectile(player, weapon, original);
    }
}
