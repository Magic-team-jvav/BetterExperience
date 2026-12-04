package org.confluence.better_experience.intergration.confluence;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.confluence.mod.api.event.GunEvent;

// 只在加载汇流时注册，将节省弹药规则应用于枪械。
public class ConfluenceGunEvents {

    @SubscribeEvent
    public void keepLargeAmmo(GunEvent.ShrinkBullet event) {
        ItemStack ammo = event.getBulletStack();
        if (ammo != null && WorldOptions.keepsAmmo(event.getPlayer().level(), ammo)) event.setInfinity(true);
    }
}
