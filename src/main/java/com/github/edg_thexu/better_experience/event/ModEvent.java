package com.github.edg_thexu.better_experience.event;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.networks.NetworkHandler;
import com.github.edg_thexu.better_experience.networks.s2c.ClientBoundConfigPacket;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;

@Mod.EventBusSubscriber(modid = Better_experience.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public class ModEvent {

    @SubscribeEvent
    public static void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            if(ModList.get().isLoaded("terra_entity")) {

                DefaultArtifactVersion version = (DefaultArtifactVersion) ModList.get().getMods().stream().filter(mod->mod.getModId().equals("terra_entity")).findAny().get().getVersion();
                if(version.compareTo(new DefaultArtifactVersion("1.1.15")) < 0) {
                    Better_experience.LOGGER.error("Terra Entity version must greater than 1.1.14, conflict with Better Experience");
                    throw new RuntimeException("Terra Entity version must greater than 1.1.14, conflict with Better Experience");
                }

            }

            NetworkHandler.register();
        });
    }

    @SubscribeEvent
    public static void registerConfig(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == CommonConfig.SPEC && ServerLifecycleHooks.getCurrentServer() != null) {
            ClientBoundConfigPacket.syncAll();
        }
    }
}
