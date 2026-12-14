package com.github.edg_thexu.better_experience.module.antirage;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.mesdag.portlib.wrapper.IPortNBTSerializable;

public final class AntiRageState implements IPortNBTSerializable<CompoundTag> {
    private static final int DECAY_TICKS = 600;
    private int deaths;
    private long nextDecay;
    private long protectionUntil;
    private boolean pendingPrompt;

    void decay(long now) {
        while (deaths > 0 && now >= nextDecay) {
            deaths--;
            nextDecay += DECAY_TICKS;
        }
    }

    void recordDeath(long now) {
        decay(now);
        pendingPrompt = deaths == 2;
        deaths = Math.min(3, deaths + 1);
        nextDecay = now + DECAY_TICKS;
        protectionUntil = 0;
    }

    int respawn(long now) {
        decay(now);
        int seconds = deaths * 10;
        protectionUntil = now + seconds * 20L;
        return seconds;
    }

    boolean protectedAt(long now) {
        return now < protectionUntil;
    }

    boolean hasPrompt() {
        return pendingPrompt;
    }

    void clearPrompt() {
        pendingPrompt = false;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("recent_deaths", deaths);
        tag.putLong("next_decay", nextDecay);
        tag.putLong("protection_until", protectionUntil);
        tag.putBoolean("pending_prompt", pendingPrompt);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        deaths = net.minecraft.util.Mth.clamp(tag.getInt("recent_deaths"), 0, 3);
        nextDecay = tag.getLong("next_decay");
        protectionUntil = tag.getLong("protection_until");
        pendingPrompt = tag.getBoolean("pending_prompt");
    }
}
