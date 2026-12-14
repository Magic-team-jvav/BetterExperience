package com.github.edg_thexu.better_experience.module.potionbag;

import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.data.component.PotionBagContents;
import com.github.edg_thexu.better_experience.init.ModAttachments;
import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.github.edg_thexu.better_experience.item.PotionBag;
import com.github.edg_thexu.better_experience.menu.PotionBagMenu;
import com.github.edg_thexu.better_experience.module.worldoptions.PortableBuffStations;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import com.github.edg_thexu.better_experience.networks.c2s.PotionApplyPacketC2S;
import com.github.edg_thexu.better_experience.utils.ModUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.common.attachment.PlayerPiggyBankContainer;
import org.confluence.mod.common.attachment.PlayerSafeContainer;
import org.confluence.mod.common.attachment.PlayerVoidVaultContainer;
import org.confluence.mod.common.item.storage.VoidBagItem;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

// 效果由服务端根据真实物品栏计算，客户端只提交偏好。
public final class PotionBagEffects {
    private PotionBagEffects() {
    }

    public static void tick(Player player) {
        if (!(player instanceof ServerPlayer) || player.tickCount % 20 != 0) return;
        collect(player);
        refresh(player);
    }

    private static void collect(Player player) {
        if (player.isSpectator() || !player.isAlive() || player.containerMenu instanceof PotionBagMenu) return;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack bag = player.getInventory().getItem(i);
            if (!(bag.getItem() instanceof PotionBag)) continue;
            if (!PotionBagStorage.read(bag).autoCollect()) continue;
            for (ItemStack item : player.getInventory().items) PotionBagStorage.insert(bag, item, item.getCount());
        }
    }

    public static void addBagEffects(ItemStack bag, int threshold, Map<MobEffect, Integer> effects) {
        addBagEffects(PotionBagStorage.read(bag), threshold, effects);
    }

    public static void addBagEffects(PotionBagContents contents, int threshold, Map<MobEffect, Integer> effects) {
        for (var entry : contents.entries()) {
            if (!entry.enabled()) continue;
            for (var effect : PotionEffectRules.potionEffects(entry.item())) {
                if (PotionEffectRules.meetsPermanentThreshold(effect.getA(), entry.count(), threshold)) {
                    effects.merge(effect.getA(), effect.getB(), Math::max);
                }
            }
        }
    }

    private static void addNormalItems(List<ItemStack> items, Map<MobEffect, Integer> effects) {
        for (ItemStack item : items) {
            addNormalItem(item, effects);
        }
    }

    private static void addNormalItem(ItemStack item, Map<MobEffect, Integer> effects) {
        if (item.isEmpty() || item.getItem() instanceof PotionBag) return;
        for (var effect : PotionEffectRules.effects(item))
            effects.merge(effect.getA(), effect.getB(), Math::max);
    }

    public static void refresh(Player entity) {
        if (!(entity instanceof ServerPlayer player)) return;
        var available = new HashMap<MobEffect, Integer>();
        var stations = new HashMap<MobEffect, Integer>();
        if (player.isAlive() && !player.isSpectator()) {
            int threshold = CommonConfig.POTION_BAG_EFFECT_COUNT.get();
            boolean autoPotion = CommonConfig.AUTO_POTION_OPEN.get();
            boolean portable = WorldOptions.enabled(player.level(), WorldOptions.Feature.PORTABLE_BUFF_STATIONS);
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack item = inventory.getItem(i);
                if (item.isEmpty()) continue;
                if (item.getItem() instanceof PotionBag) addBagEffects(item, threshold, available);
                else if (autoPotion) addNormalItem(item, available);
                if (portable && i < inventory.items.size()) PortableBuffStations.collect(item, stations);
            }
            if (autoPotion) {
                addNormalItems(player.getEnderChestInventory().items, available);
                if (OptionalMod.CONFLUENCE.isLoaded()) {
                    addNormalItems(PlayerPiggyBankContainer.of(player).items, available);
                    addNormalItems(PlayerSafeContainer.of(player).items, available);
                    if (VoidBagItem.hasOpenBag(player)) {
                        addNormalItems(PlayerVoidVaultContainer.of(player).items, available);
                    }
                }
            }
        }
        var data = player.getData(ModAttachments.AUTO_POTION);
        var desired = new HashMap<>(available);
        desired.keySet().removeIf(data::isForbidden);
        var previous = new HashMap<>(data.getCachedPotions());
        // 效果缓存不写入存档，玩家上线后重新核对已保存的效果。
        if (previous.isEmpty()) previous.putAll(data.getPotions());
        for (var effect : previous.entrySet()) {
            if (effect.getValue().equals(desired.get(effect.getKey()))) continue;
            MobEffectInstance active = player.getEffect(effect.getKey());
            if (active != null) {
                MobEffectInstance retained = withoutGrant(active, effect.getValue());
                if (retained == active) continue;
                player.removeEffect(effect.getKey());
                if (retained != null) player.addEffect(retained);
            }
        }
        for (var effect : desired.entrySet()) {
            MobEffectInstance active = player.getEffect(effect.getKey());
            if (active == null || active.getAmplifier() < effect.getValue()) {
                player.addEffect(new MobEffectInstance(effect.getKey(), -1, effect.getValue(), false, false));
            }
        }
        // 同级或更强的常驻效果已生效时，不再刷新增益站的限时效果。
        stations.forEach((effect, amplifier) -> {
            if (!data.isForbidden(effect) && desired.getOrDefault(effect, -1) < amplifier)
                player.addEffect(new MobEffectInstance(effect, 40, amplifier));
        });
        boolean changed = !data.getPotions().equals(available) || !data.getCachedPotions().equals(desired);
        data.getPotions().clear();
        data.getPotions().putAll(available);
        data.getCachedPotions().clear();
        data.getCachedPotions().putAll(desired);
        if (changed) ModUtils.sendToPlayer(player, new PotionApplyPacketC2S(data));
    }

    // 更强的限时药水可能遮蔽常驻效果，清理时也要撤销被遮蔽的效果。
    public static MobEffectInstance withoutGrant(MobEffectInstance active, int amplifier) {
        CompoundTag saved = active.save(new CompoundTag());
        CompoundTag cleaned = trimGrant(saved.copy(), amplifier);
        if (cleaned == null) return null;
        cleaned.put("Id", saved.get("Id").copy());
        return cleaned.equals(saved) ? active : MobEffectInstance.load(cleaned);
    }

    private static CompoundTag trimGrant(CompoundTag details, int amplifier) {
        if (details.contains("HiddenEffect", Tag.TAG_COMPOUND)) {
            CompoundTag hidden = trimGrant(details.getCompound("HiddenEffect"), amplifier);
            if (hidden == null) details.remove("HiddenEffect");
            else details.put("HiddenEffect", hidden);
        }
        if (details.getInt("Duration") != -1 || details.getInt("Amplifier") != amplifier) return details;
        return details.contains("HiddenEffect", Tag.TAG_COMPOUND) ? details.getCompound("HiddenEffect") : null;
    }
}
