package org.confluence.better_experience.module.ammochain;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.alchemy.PotionContents;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.data.component.AmmoChainCursor;
import org.confluence.better_experience.data.component.AmmoChainSettings;
import org.confluence.better_experience.init.ModDataComponentTypes;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.intergration.confluence.ConfluenceGunSupport;
import org.confluence.better_experience.item.AmmoChain;

import java.util.function.Predicate;

// 选择弹药只读取游标，实际射击成功后才推进位置。
public final class AmmoChainManager {
    public static final TagKey<Item> AMMO = TagKey.create(Registries.ITEM, Better_experience.space("ammo"));
    private static final TagKey<Item> CONFLUENCE_AMMO = TagKey.create(Registries.ITEM, ResourceLocation.parse("confluence:ammo"));

    private record Active(ItemStack stack, AmmoChainSettings settings, AmmoChainCursor cursor) {
    }

    private AmmoChainManager() {
    }

    public static boolean isAmmo(ItemStack stack) {
        return stack.is(AMMO) || OptionalMod.CONFLUENCE.isLoaded() && stack.is(CONFLUENCE_AMMO);
    }

    public static boolean isCatalogAmmo(ItemStack stack, FeatureFlagSet enabledFeatures) {
        if (stack.is(Items.TIPPED_ARROW)) {
            var contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            return contents.potion().filter(potion -> potion.value().isEnabled(enabledFeatures)).stream()
                .anyMatch(potion -> ItemStack.isSameItemSameComponents(stack, PotionContents.createItemStack(Items.TIPPED_ARROW, potion)));
        }
        return ItemStack.isSameItemSameComponents(stack, stack.getItem().getDefaultInstance());
    }

    public static Predicate<ItemStack> projectilePredicate(Player player, ItemStack weapon) {
        if (weapon.getItem() instanceof ProjectileWeaponItem item) {
            return item.getAllSupportedProjectiles(weapon).or(item.getSupportedHeldProjectiles(weapon));
        }
        if (OptionalMod.CONFLUENCE.isLoaded() && ConfluenceGunSupport.isGun(weapon)) {
            return ammo -> ConfluenceGunSupport.compatible(player, ammo, weapon);
        }
        return ammo -> false;
    }

    public static boolean controls(Player player, ItemStack weapon) {
        return active(player, projectilePredicate(player, weapon)) != null;
    }

    public static ItemStack projectile(Player player, ItemStack weapon, ItemStack fallback) {
        return gunProjectile(player, weapon, projectilePredicate(player, weapon), fallback);
    }

    public static ItemStack gunProjectile(Player player, ItemStack weapon, Predicate<ItemStack> compatible, ItemStack fallback) {
        if (weapon.isEmpty()) return fallback;
        var active = active(player, compatible);
        if (active == null) return fallback;
        var cursor = AmmoChainQueue.choose(active.settings, active.cursor, index -> {
            var sample = active.settings.entries().get(index).ammo();
            return compatible.test(sample) && !findAmmo(player, sample).isEmpty();
        });
        return cursor.map(value -> findAmmo(player, active.settings.entries().get(value.index()).ammo())).orElse(ItemStack.EMPTY);
    }

    private static Active active(Player player, Predicate<ItemStack> compatible) {
        if (player.isSpectator()) return null;
        // 优先使用第一个适配武器的已启用弹药链，即使它没有可用弹药。
        for (int slot = 0; slot < player.getInventory().items.size(); slot++) {
            var active = active(player.getInventory().items.get(slot), compatible);
            if (active != null) return active;
        }
        return active(player.getOffhandItem(), compatible);
    }

    private static Active active(ItemStack stack, Predicate<ItemStack> compatible) {
        if (!(stack.getItem() instanceof AmmoChain)) return null;
        var settings = stack.getOrDefault(ModDataComponentTypes.AMMO_CHAIN_SETTINGS.get(), AmmoChainSettings.defaults());
        if (!settings.enabled() || settings.entries().stream().noneMatch(entry -> !entry.isEmpty() && compatible.test(entry.ammo())))
            return null;
        return new Active(stack, settings, stack.getOrDefault(ModDataComponentTypes.AMMO_CHAIN_CURSOR.get(), AmmoChainCursor.DEFAULT));
    }

    private static ItemStack findAmmo(Player player, ItemStack sample) {
        for (var stack : player.getInventory().items) {
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, sample)) return stack;
        }
        ItemStack offhand = player.getOffhandItem();
        if (!offhand.isEmpty() && ItemStack.isSameItemSameComponents(offhand, sample)) return offhand;
        return ItemStack.EMPTY;
    }

    public static boolean hasAmmo(Player player, ItemStack sample) {
        return !sample.isEmpty() && !findAmmo(player, sample).isEmpty();
    }

    public static void shot(Player player, ItemStack weapon, ItemStack projectile) {
        if (!(player instanceof ServerPlayer) || projectile.isEmpty()) return;
        var sample = projectile.copyWithCount(1);
        sample.remove(DataComponents.INTANGIBLE_PROJECTILE);
        var compatible = projectilePredicate(player, weapon);
        var active = active(player, compatible);
        if (active == null) return;
        // 回调前可能已耗尽背包中的最后一发，因此也要考虑本次射出的弹药。
        var cursor = AmmoChainQueue.choose(active.settings, active.cursor, index -> {
            var configured = active.settings.entries().get(index).ammo();
            return compatible.test(configured) && (ItemStack.isSameItemSameComponents(configured, sample)
                || !findAmmo(player, configured).isEmpty());
        });
        if (cursor.isEmpty() || !ItemStack.isSameItemSameComponents(active.settings.entries().get(cursor.get().index()).ammo(), sample))
            return;
        active.stack.set(ModDataComponentTypes.AMMO_CHAIN_CURSOR.get(), AmmoChainQueue.advance(active.settings, cursor.get()));
        player.getInventory().setChanged();
        player.containerMenu.broadcastChanges();
    }
}
