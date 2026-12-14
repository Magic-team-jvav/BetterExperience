package com.github.edg_thexu.better_experience.client;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(modid = Better_experience.MODID, value = Dist.CLIENT)
public final class WorldOptionsClient {
    @SubscribeEvent
    public static void disconnected(ClientPlayerNetworkEvent.LoggingOut event) {
        WorldOptions.acceptClientValues(WorldOptions.Values.DEFAULT);
    }
}
