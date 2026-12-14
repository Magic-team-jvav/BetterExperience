package com.github.edg_thexu.better_experience.client.event;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.client.StaffKeyMappings;
import com.github.edg_thexu.better_experience.client.gui.AmmoChainScreen;
import com.github.edg_thexu.better_experience.client.gui.SettingsHomeScreen;
import com.github.edg_thexu.better_experience.client.gui.container.AutoFishScreen;
import com.github.edg_thexu.better_experience.client.gui.container.PotionBagScreen;
import com.github.edg_thexu.better_experience.client.gui.container.ShimmerScreen;
import com.github.edg_thexu.better_experience.client.gui.container.WoodenArrowScreen;
import com.github.edg_thexu.better_experience.client.renderer.AutoFishBlockRenderer;
import com.github.edg_thexu.better_experience.client.renderer.AutoSellBlockRenderer;
import com.github.edg_thexu.better_experience.init.ModBlocks;
import com.github.edg_thexu.better_experience.init.ModMenus;
import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.ModelEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.InterModEnqueueEvent;

@Mod.EventBusSubscriber(modid = Better_experience.MODID, bus = Mod.EventBusSubscriber.Bus.MOD,value = Dist.CLIENT)
public class ClientModEvent {
    @SubscribeEvent
    public static void fishingModel(ModelEvent.RegisterAdditional event) {
        event.register(AutoFishBlockRenderer.CAST_ROD_MODEL);
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        event.register(StaffKeyMappings.WORLD_OPTIONS);
        event.register(StaffKeyMappings.SELECT_MODIFIER);
        event.register(StaffKeyMappings.SPACE_SETTINGS);
    }

    @SubscribeEvent
    public static void onClientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            MenuScreens.register(ModMenus.SHIMMER.get(), ShimmerScreen::new);
            MenuScreens.register(ModMenus.AMMO_CHAIN_MENU.get(), AmmoChainScreen::new);
            MenuScreens.register(ModMenus.WOODEN_ARROW_MENU.get(), WoodenArrowScreen::new);
            MenuScreens.register(ModMenus.AUTO_FISH_MENU.get(), AutoFishScreen::new);
            MenuScreens.register(ModMenus.POTION_BAG_MENU.get(), PotionBagScreen::new);

        });
    }

    @SubscribeEvent
    public static void onEnqueue(final InterModEnqueueEvent event) {
        var container = ModList.get().getModContainerById(Better_experience.MODID).orElseThrow();
        container.registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new ConfigScreenHandler.ConfigScreenFactory(parent ->
                new SettingsHomeScreen(container, parent)));
    }

    @SubscribeEvent
    public static void registerEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        if (OptionalMod.CONFLUENCE.isLoaded())
            event.registerBlockEntityRenderer(ModBlocks.AUTO_SELL_BLOCK_ENTITY.get(), c -> new AutoSellBlockRenderer());
        event.registerBlockEntityRenderer(ModBlocks.AUTO_FISH_BLOCK_ENTITY.get(), c -> new AutoFishBlockRenderer());

    }
}
