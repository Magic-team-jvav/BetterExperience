package com.github.edg_thexu.better_experience.networks;

import com.github.edg_thexu.better_experience.networks.c2s.*;
import com.github.edg_thexu.better_experience.networks.s2c.FishingFilterSnapshotPacket;
import com.github.edg_thexu.better_experience.networks.s2c.SyncDataS2C;
import com.github.edg_thexu.better_experience.networks.s2c.VoidCargoPacket;
import com.github.edg_thexu.better_experience.networks.s2c.VoidStaffRejectedPacket;
import org.mesdag.portlib.event.PortEventHandler;
import org.mesdag.portlib.event.network.PortRegisterPayloadHandlersEvent;

public final class ModPayloads {
    private ModPayloads() {
    }

    public static void init() {
        PortEventHandler.addListener(ModPayloads::register);
    }

    private static void register(PortRegisterPayloadHandlersEvent event) {
        var handler = event.registrar("1");
        handler.registerInGameC2S(AmmoChainSettingsPacketC2S.class, AmmoChainSettingsPacketC2S.ID, AmmoChainSettingsPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(AntiRageSettingsPacket.class, AntiRageSettingsPacket.ID, AntiRageSettingsPacket.STREAM_CODEC);
        handler.registerInGameC2S(BreakBlocksPacketC2S.class, BreakBlocksPacketC2S.ID, BreakBlocksPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(FishingFilterApplyPacket.class, FishingFilterApplyPacket.ID, FishingFilterApplyPacket.STREAM_CODEC);
        handler.registerInGameC2S(FluidStaffActionPacketC2S.class, FluidStaffActionPacketC2S.ID, FluidStaffActionPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(FluidStaffSettingsPacketC2S.class, FluidStaffSettingsPacketC2S.ID, FluidStaffSettingsPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(PlaceBlocksPacketC2S.class, PlaceBlocksPacketC2S.ID, PlaceBlocksPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(SearchJeiIngredientsPacketC2S.class, SearchJeiIngredientsPacketC2S.ID, SearchJeiIngredientsPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(SpaceBezierSelectionPacketC2S.class, SpaceBezierSelectionPacketC2S.ID, SpaceBezierSelectionPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(SpaceStaffSettingsPacketC2S.class, SpaceStaffSettingsPacketC2S.ID, SpaceStaffSettingsPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(StaffSelectionPacketC2S.class, StaffSelectionPacketC2S.ID, StaffSelectionPacketC2S.STREAM_CODEC);
        handler.registerInGameC2S(VoidStaffPlacePacket.class, VoidStaffPlacePacket.ID, VoidStaffPlacePacket.STREAM_CODEC);
        handler.registerInGameC2S(VoidStaffStatePacket.class, VoidStaffStatePacket.ID, VoidStaffStatePacket.STREAM_CODEC);
        handler.registerInGameS2C(FishingFilterSnapshotPacket.class, FishingFilterSnapshotPacket.ID, FishingFilterSnapshotPacket.STREAM_CODEC);
        handler.registerInGameS2C(SyncDataS2C.class, SyncDataS2C.ID, SyncDataS2C.STREAM_CODEC);
        handler.registerInGameS2C(VoidCargoPacket.class, VoidCargoPacket.ID, VoidCargoPacket.STREAM_CODEC);
        handler.registerInGameS2C(VoidStaffRejectedPacket.class, VoidStaffRejectedPacket.ID, VoidStaffRejectedPacket.STREAM_CODEC);
    }
}
