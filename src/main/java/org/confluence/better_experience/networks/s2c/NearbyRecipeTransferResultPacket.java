package org.confluence.better_experience.networks.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.intergration.jei.BetterExperienceJeiPlugin;

public record NearbyRecipeTransferResultPacket(int transferId, boolean success) implements CustomPacketPayload {
    public static final Type<NearbyRecipeTransferResultPacket> TYPE =
        new Type<>(Better_experience.space("nearby_recipe_transfer_result"));
    public static final StreamCodec<FriendlyByteBuf, NearbyRecipeTransferResultPacket> STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, NearbyRecipeTransferResultPacket::transferId,
            ByteBufCodecs.BOOL, NearbyRecipeTransferResultPacket::success,
            NearbyRecipeTransferResultPacket::new);

    @Override
    public Type<NearbyRecipeTransferResultPacket> type() {
        return TYPE;
    }

    public static void handle(NearbyRecipeTransferResultPacket packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (OptionalMod.JEI.isLoaded()) {
                BetterExperienceJeiPlugin.completeNearbyTransfer(packet.transferId, packet.success);
            }
        });
    }
}
