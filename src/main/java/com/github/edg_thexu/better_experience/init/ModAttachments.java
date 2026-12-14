package com.github.edg_thexu.better_experience.init;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.attachment.AutoPotionAttachment;
import com.github.edg_thexu.better_experience.attachment.TempAttachment;
import com.github.edg_thexu.better_experience.module.antirage.AntiRageState;
import com.github.edg_thexu.better_experience.module.lootpity.LootPityState;
import org.mesdag.portlib.attachment.PortAttachmentType;
import org.mesdag.portlib.registries.PortAttachmentRegistration;
import org.mesdag.portlib.registries.PortRegisterHandler;
import org.mesdag.portlib.registries.PortRegistryEntry;

public final class ModAttachments {
    private static final PortAttachmentRegistration TYPES = PortRegisterHandler.attachment(Better_experience.MODID);

    public static final PortRegistryEntry<PortAttachmentType<?>, PortAttachmentType<AutoPotionAttachment>> AUTO_POTION = TYPES.register("auto_potion", () -> PortAttachmentType.serializable(AutoPotionAttachment::new).copyOnDeath().build());
    public static final PortRegistryEntry<PortAttachmentType<?>, PortAttachmentType<TempAttachment>> TEMP_DATA = TYPES.register("temp_data", () -> PortAttachmentType.serializable(TempAttachment::new).copyOnDeath().build());
    public static final PortRegistryEntry<PortAttachmentType<?>, PortAttachmentType<AntiRageState>> ANTI_RAGE = TYPES.register("anti_rage", () -> PortAttachmentType.serializable(AntiRageState::new).copyOnDeath().build());
    public static final PortRegistryEntry<PortAttachmentType<?>, PortAttachmentType<LootPityState>> LOOT_PITY = TYPES.register("loot_pity", () -> PortAttachmentType.serializable(LootPityState::new).copyOnDeath().build());

    public static void init() {
    }
}
