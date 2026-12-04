package org.confluence.better_experience.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.module.worldoptions.WorldOptions;

@EventBusSubscriber(modid = Better_experience.MODID, value = Dist.CLIENT)
public final class WorldOptionsClient {
    @SubscribeEvent
    public static void disconnected(ClientPlayerNetworkEvent.LoggingOut event) {
        WorldOptions.acceptClientValues(WorldOptions.Values.DEFAULT);
    }
}
