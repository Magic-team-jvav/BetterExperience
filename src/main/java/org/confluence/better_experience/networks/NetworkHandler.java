package org.confluence.better_experience.networks;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.confluence.better_experience.networks.c2s.*;
import org.confluence.better_experience.networks.s2c.*;


public final class NetworkHandler {

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("40");
        registrar.playToServer(FishingFilterApplyPacket.TYPE, FishingFilterApplyPacket.STREAM_CODEC, FishingFilterApplyPacket::handle);
        registrar.playToClient(FishingFilterSnapshotPacket.TYPE, FishingFilterSnapshotPacket.STREAM_CODEC, FishingFilterSnapshotPacket::handle);
        registrar.playToServer(AntiRageSettingsPacket.TYPE, AntiRageSettingsPacket.STREAM_CODEC, AntiRageSettingsPacket::handle);
        registrar.playToClient(AntiRageSnapshotPacket.TYPE, AntiRageSnapshotPacket.STREAM_CODEC, AntiRageSnapshotPacket::handle);
        registrar.playToServer(WorldOptionsPacket.TYPE, WorldOptionsPacket.STREAM_CODEC, WorldOptionsPacket::handle);
        registrar.playToClient(WorldOptionsSnapshotPacket.TYPE, WorldOptionsSnapshotPacket.STREAM_CODEC, WorldOptionsSnapshotPacket::handle);
        registrar.playToServer(SpawnControlPacket.TYPE, SpawnControlPacket.STREAM_CODEC, SpawnControlPacket::handle);
        registrar.playToClient(SpawnSnapshotPacket.TYPE, SpawnSnapshotPacket.STREAM_CODEC, SpawnSnapshotPacket::handle);
        registrar.playToServer(VoidStaffPlacePacket.TYPE, VoidStaffPlacePacket.STREAM_CODEC, VoidStaffPlacePacket::handle);
        registrar.playToServer(VoidStaffStatePacket.TYPE, VoidStaffStatePacket.STREAM_CODEC, VoidStaffStatePacket::handle);
        registrar.playToClient(VoidCargoPacket.TYPE, VoidCargoPacket.STREAM_CODEC, VoidCargoPacket::handle);
        registrar.playToClient(VoidStaffRejectedPacket.TYPE, VoidStaffRejectedPacket.STREAM_CODEC, VoidStaffRejectedPacket::handle);
        registrar.playToServer(AmmoChainSettingsPacketC2S.TYPE, AmmoChainSettingsPacketC2S.STREAM_CODEC, AmmoChainSettingsPacketC2S::handle);
        registrar.playBidirectional(PotionApplyPacketC2S.TYPE, PotionApplyPacketC2S.STREAM_CODEC, PotionApplyPacketC2S::handle);
        registrar.playToServer(FluidStaffSettingsPacketC2S.TYPE, FluidStaffSettingsPacketC2S.STREAM_CODEC, FluidStaffSettingsPacketC2S::handle);
        registrar.playToServer(FluidStaffActionPacketC2S.TYPE, FluidStaffActionPacketC2S.STREAM_CODEC, FluidStaffActionPacketC2S::handle);
        registrar.playToServer(PlaceBlocksPacketC2S.TYPE, PlaceBlocksPacketC2S.STREAM_CODEC, PlaceBlocksPacketC2S::handle);
        registrar.playToServer(SpaceStaffSettingsPacketC2S.TYPE, SpaceStaffSettingsPacketC2S.STREAM_CODEC, SpaceStaffSettingsPacketC2S::handle);
        registrar.playToServer(SpaceBezierSelectionPacketC2S.TYPE, SpaceBezierSelectionPacketC2S.STREAM_CODEC, SpaceBezierSelectionPacketC2S::handle);
        registrar.playToServer(BreakBlocksPacketC2S.TYPE, BreakBlocksPacketC2S.STREAM_CODEC, BreakBlocksPacketC2S::handle);
        registrar.playToServer(StaffSelectionPacketC2S.TYPE, StaffSelectionPacketC2S.STREAM_CODEC, StaffSelectionPacketC2S::handle);
        registrar.playToServer(ServerBoundPacketC2S.TYPE, ServerBoundPacketC2S.STREAM_CODEC, ServerBoundPacketC2S::handle);
        registrar.playToServer(SearchJeiIngredientsPacketC2S.TYPE, SearchJeiIngredientsPacketC2S.STREAM_CODEC, SearchJeiIngredientsPacketC2S::handle);
        registrar.playToClient(NearbyRecipeTransferResultPacket.TYPE, NearbyRecipeTransferResultPacket.STREAM_CODEC, NearbyRecipeTransferResultPacket::handle);

        registrar.playToClient(EnderChestItemsS2C.TYPE, EnderChestItemsS2C.STREAM_CODEC, EnderChestItemsS2C::handle);
        registrar.playToClient(ClientBoundConfigPacket.TYPE, ClientBoundConfigPacket.STREAM_CODEC, ClientBoundConfigPacket::handle);
        registrar.playToClient(SyncDataS2C.TYPE, SyncDataS2C.STREAM_CODEC, SyncDataS2C::handle);
    }
}
