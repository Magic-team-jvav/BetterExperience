package org.confluence.better_experience.attachment;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.common.util.INBTSerializable;
import org.jetbrains.annotations.UnknownNullability;

public class TempAttachment implements INBTSerializable<CompoundTag> {

    private boolean nearbyRecipeTransfer;

    public boolean nearbyRecipeTransfer() {
        return nearbyRecipeTransfer;
    }

    public void setNearbyRecipeTransfer(boolean enabled) {
        nearbyRecipeTransfer = enabled;
    }

    @Override
    public @UnknownNullability CompoundTag serializeNBT(HolderLookup.Provider provider) {
        return new CompoundTag();
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag tag) {

    }
}
