package com.github.edg_thexu.better_experience.networks.c2s;

import com.github.edg_thexu.better_experience.attachment.AutoPotionAttachment;
import com.github.edg_thexu.better_experience.init.ModAttachments;
import com.github.edg_thexu.better_experience.module.potionbag.PotionBagEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PotionApplyPacketC2S {

    AutoPotionAttachment attachment;

    public PotionApplyPacketC2S(AutoPotionAttachment attachment) {
        this.attachment = attachment;
    }

    public PotionApplyPacketC2S(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readAnySizeNbt();
        attachment = new AutoPotionAttachment();
        attachment.deserializeNBT(null, tag);
    }

    public static PotionApplyPacketC2S decode(FriendlyByteBuf buffer) {
        return new PotionApplyPacketC2S(buffer);
    }

    public static void encode(PotionApplyPacketC2S packet, FriendlyByteBuf buf) {
        buf.writeNbt(packet.attachment.serializeNBT(null));
    }

    public static void handle(PotionApplyPacketC2S packet, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> {
            var player = context.getSender();
            if (player != null) {
                player.getData(ModAttachments.AUTO_POTION).copyPreferences(packet.attachment);
                PotionBagEffects.refresh(player);
            } else if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.getData(ModAttachments.AUTO_POTION).copyFromServer(packet.attachment);
            }
        });
        context.setPacketHandled(true);
    }
}
