package org.confluence.better_experience.client.event;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.StaffKeyMappings;
import org.confluence.better_experience.client.buffer.StaffHighlightShader;
import org.confluence.better_experience.client.gui.AmmoChainScreen;
import org.confluence.better_experience.client.gui.container.AutoFishScreen;
import org.confluence.better_experience.client.gui.container.PotionBagScreen;
import org.confluence.better_experience.client.gui.container.ShimmerScreen;
import org.confluence.better_experience.client.gui.container.WoodenArrowScreen;
import org.confluence.better_experience.client.renderer.AutoFishBlockRenderer;
import org.confluence.better_experience.client.renderer.AutoSellBlockRenderer;
import org.confluence.better_experience.init.ModBlocks;
import org.confluence.better_experience.init.ModMenus;
import org.confluence.better_experience.intergration.OptionalMod;

import java.io.IOException;

@EventBusSubscriber(modid = Better_experience.MODID, value = Dist.CLIENT)
public class ClientModEvent {

    @SubscribeEvent
    public static void registerStaffShader(RegisterShadersEvent event) throws IOException {
        StaffHighlightShader.register(event);
    }

    @SubscribeEvent
    public static void registerFishingRodModel(ModelEvent.RegisterAdditional event) {
        event.register(AutoFishBlockRenderer.CAST_ROD_MODEL);
    }

    @SubscribeEvent
    public static void registerStaffKeys(RegisterKeyMappingsEvent event) {
        event.register(StaffKeyMappings.SELECT_MODIFIER);
        event.register(StaffKeyMappings.SPACE_SETTINGS);
        event.register(StaffKeyMappings.WORLD_OPTIONS);
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.WOODEN_ARROW_MENU.get(), WoodenArrowScreen::new);
        event.register(ModMenus.AMMO_CHAIN_MENU.get(), AmmoChainScreen::new);
        event.register(ModMenus.AUTO_FISH_MENU.get(), AutoFishScreen::new);
        event.register(ModMenus.POTION_BAG_MENU.get(), PotionBagScreen::new);
        event.register(ModMenus.SHIMMER.get(), ShimmerScreen::new);

    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlocks.AUTO_FISH_BLOCK_ENTITY.get(), c -> new AutoFishBlockRenderer());
        if (OptionalMod.CONFLUENCE.isLoaded()) {
            event.registerBlockEntityRenderer(ModBlocks.AUTO_SELL_BLOCK_ENTITY.get(), c -> new AutoSellBlockRenderer());

        }

    }
}
