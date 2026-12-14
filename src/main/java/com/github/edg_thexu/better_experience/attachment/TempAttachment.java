package com.github.edg_thexu.better_experience.attachment;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.mesdag.portlib.wrapper.IPortNBTSerializable;

public class TempAttachment implements IPortNBTSerializable<CompoundTag> {

    private boolean nearbyRecipeTransfer;

    public boolean nearbyRecipeTransfer() {
        return nearbyRecipeTransfer;
    }

    public void setNearbyRecipeTransfer(boolean enabled) {
        nearbyRecipeTransfer = enabled;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("NearbyRecipeTransfer", nearbyRecipeTransfer);
        return tag;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {
        nearbyRecipeTransfer = tag.getBoolean("NearbyRecipeTransfer");
    }
}
