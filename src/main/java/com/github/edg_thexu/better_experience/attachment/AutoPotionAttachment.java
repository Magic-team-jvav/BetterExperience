package com.github.edg_thexu.better_experience.attachment;

import com.github.edg_thexu.better_experience.networks.NetworkHandler;
import com.github.edg_thexu.better_experience.networks.c2s.PotionApplyPacketC2S;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import org.jetbrains.annotations.UnknownNullability;
import org.mesdag.portlib.wrapper.IPortNBTSerializable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

public class AutoPotionAttachment implements IPortNBTSerializable<CompoundTag> {

    Map<MobEffect, Integer> potions = new HashMap<>();
    Map<MobEffect, Integer> _potions = new HashMap<>();
    // 玩家选择停用的效果。
    HashSet<MobEffect> forbiddens = new HashSet<>();
    boolean dirty = false;

    @Override
    public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        List<String> list = potions.keySet().stream().map(integer -> BuiltInRegistries.MOB_EFFECT.getKey(integer).toString()).toList();
        List<Integer> amps = potions.values().stream().toList();
        int size = list.size();
        tag.putInt("size", size);
        for (int i = 0; i < size; i++) {
            tag.putString("potion" + i, list.get(i));
            tag.putInt("amp" + i, amps.get(i));
        }
        tag.putInt("forbiddenSize", forbiddens.size());
        List<MobEffect> forbiddenList = forbiddens.stream().toList();
        for (int i = 0; i < forbiddens.size(); i++) {
            ResourceLocation location = BuiltInRegistries.MOB_EFFECT.getKey(forbiddenList.get(i));
            if (location == null) {
                continue;
            }
            tag.putString("forbidden" + i, location.toString());
        }
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        int size = net.minecraft.util.Mth.clamp(tag.getInt("size"), 0, BuiltInRegistries.MOB_EFFECT.size());
        potions = new HashMap<>();
        for (int i = 0; i < size; i++) {
            String potion = tag.getString("potion" + i);
            int amp = tag.getInt("amp" + i);
            ResourceLocation location = ResourceLocation.tryParse(potion);
            if (location == null) {
                continue;
            }
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(location);
            if (effect == null) {
                continue;
            }
            potions.put(effect, amp);
        }
        forbiddens.clear();
        int forbiddenSize = net.minecraft.util.Mth.clamp(tag.getInt("forbiddenSize"), 0, BuiltInRegistries.MOB_EFFECT.size());
        for (int i = 0; i < forbiddenSize; i++) {
            String potion = tag.getString("forbidden" + i);
            ResourceLocation location = ResourceLocation.tryParse(potion);
            if (location == null) {
                continue;
            }
            MobEffect effect = BuiltInRegistries.MOB_EFFECT.get(location);
            if (effect == null) {
                continue;
            }
            forbiddens.add(effect);
        }
    }

    public void removePotion(MobEffect potion) {
        if (potions.remove(potion) != null) {
            dirty = true;
        }
    }

    public void addForbidden(MobEffect potion) {
        if (forbiddens.add(potion)) {
            dirty = true;
        }
    }

    public void removeForbidden(MobEffect potion) {
        if (forbiddens.remove(potion)) {
            dirty = true;
        }
    }

    public boolean isForbidden(MobEffect potion) {
        return forbiddens.contains(potion);
    }

    public void addPotion(MobEffect potion, int amp) {
        if (potions.containsKey(potion)) {
            if (potions.get(potion) < amp) {
                potions.put(potion, amp);
                dirty = true;
            }
        } else {
            potions.put(potion, amp);
            dirty = true;
        }
    }

    public Map<MobEffect, Integer> getPotions() {
        return potions;
    }

    public Map<MobEffect, Integer> getCachedPotions() {
        return _potions;
    }

    public void sync() {
        sync(false);
    }

    public void sync(boolean force) {
        if (!force && !dirty) return;
        AutoPotionAttachment preferences = new AutoPotionAttachment();
        preferences.forbiddens = new HashSet<>(forbiddens);
        NetworkHandler.CHANNEL.sendToServer(new PotionApplyPacketC2S(preferences));
        dirty = false;
    }

    public void copyPreferences(AutoPotionAttachment attachment) {
        this.forbiddens = new HashSet<>(attachment.forbiddens);
    }

    public void copyFromServer(AutoPotionAttachment attachment) {
        copyPreferences(attachment);
        this.potions = new HashMap<>(attachment.potions);
        this._potions = new HashMap<>(attachment.potions);
    }

}
