package org.confluence.better_experience.networks.c2s;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.intergration.jei.NearbyRecipeTransfer;
import org.confluence.better_experience.networks.s2c.NearbyRecipeTransferResultPacket;

public record SearchJeiIngredientsPacketC2S(int menuId, ResourceLocation recipeId, int transferId,
                                            boolean maxTransfer) implements CustomPacketPayload {
    public static final Type<SearchJeiIngredientsPacketC2S> TYPE =
        new Type<>(Better_experience.space("search_jei_ingredients_packet_c2s"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SearchJeiIngredientsPacketC2S> STREAM_CODEC =
        StreamCodec.composite(ByteBufCodecs.VAR_INT, SearchJeiIngredientsPacketC2S::menuId,
            ResourceLocation.STREAM_CODEC, SearchJeiIngredientsPacketC2S::recipeId,
            ByteBufCodecs.VAR_INT, SearchJeiIngredientsPacketC2S::transferId,
            ByteBufCodecs.BOOL, SearchJeiIngredientsPacketC2S::maxTransfer,
            SearchJeiIngredientsPacketC2S::new);

    @Override
    public Type<SearchJeiIngredientsPacketC2S> type() {
        return TYPE;
    }

    public static void handle(SearchJeiIngredientsPacketC2S packet, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                boolean success = NearbyRecipeTransfer.fill(player, packet.menuId, packet.recipeId, packet.maxTransfer);
                if (packet.transferId > 0) {
                    context.reply(new NearbyRecipeTransferResultPacket(packet.transferId, success));
                }
            }
        });
    }
}
