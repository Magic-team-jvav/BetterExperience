package org.confluence.better_experience.intergration.confluence;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.neoforged.bus.api.SubscribeEvent;
import org.confluence.better_experience.module.ammochain.AmmoChainManager;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.confluence.mod.api.event.ranged.ArrowSelectionEvent;
import org.confluence.mod.api.event.ranged.ArrowVolleyEvent;
import org.confluence.mod.api.event.ranged.GunEvent;
import org.confluence.mod.api.event.ranged.RepeaterFeedEvent;

public final class ConfluenceAmmoEvents {
    @SubscribeEvent
    public void selectBullet(GunEvent.ResolveAmmo event) {
        if (ConfluenceGunSupport.isGun(event.getWeapon())) {
            event.setAmmo(AmmoChainManager.projectile(event.getPlayer(), event.getWeapon(), event.getAmmo()));
        }
    }

    @SubscribeEvent
    public void fired(GunEvent.ShotFired event) {
        if (event.getProjectileCount() > 0) {
            AmmoChainManager.shot(event.getPlayer(), event.getWeapon(), event.getAmmoSample());
        }
    }

    @SubscribeEvent
    public void selectArrow(ArrowSelectionEvent event) {
        event.setAmmo(AmmoChainManager.projectile(event.getEntity(), event.getWeapon(), event.getAmmo()));
    }

    @SubscribeEvent
    public void volley(ArrowVolleyEvent event) {
        if (event.getEntity() instanceof Player player) {
            AmmoChainManager.shot(player, event.getWeapon(), event.getAmmo());
        }
    }

    @SubscribeEvent
    public void feed(RepeaterFeedEvent event) {
        Player player = event.getEntity();
        ItemStack weapon = event.getWeapon();
        if (!AmmoChainManager.controls(player, weapon)) return;
        event.setSource(simulate -> {
            ItemStack ammo = player.getProjectile(weapon);
            if (ammo.isEmpty()) return ItemStack.EMPTY;
            return ProjectileWeaponItem.useAmmo(weapon, simulate ? ammo.copy() : ammo, player, false);
        });
    }

    @SubscribeEvent
    public void keepLargeAmmo(GunEvent.ShrinkBullet event) {
        ItemStack ammo = event.getBulletStack();
        if (ammo != null && WorldOptions.keepsAmmo(event.getPlayer().level(), ammo)) event.setInfinity(true);
    }
}
