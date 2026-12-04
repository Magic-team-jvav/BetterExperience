package org.confluence.better_experience.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.gui.SettingsHomeScreen;
import org.confluence.better_experience.config.ClientConfig;


@Mod(value = Better_experience.MODID, dist = Dist.CLIENT)
public class ClientBE {

    public ClientBE(IEventBus modEventBus, ModContainer container) {

        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.init());
        container.registerExtensionPoint(IConfigScreenFactory.class, SettingsHomeScreen::new);
    }
}
