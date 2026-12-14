package com.github.edg_thexu.better_experience;

import com.github.edg_thexu.better_experience.config.ClientConfig;
import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.init.*;
import com.github.edg_thexu.better_experience.intergration.confluence.ConfluenceAmmoEvents;
import com.github.edg_thexu.better_experience.intergration.confluence.ConfluenceEvents;
import com.github.edg_thexu.better_experience.intergration.confluence.ConfluenceHelper;
import com.github.edg_thexu.better_experience.module.potionbag.PotionBagQuickUse;
import com.github.edg_thexu.better_experience.module.worldoptions.WoodenArrowRecipe;
import com.github.edg_thexu.better_experience.networks.ModPayloads;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@SuppressWarnings("removal")
@Mod(Better_experience.MODID)
public class Better_experience {
    public static final String MODID = "better_experience";

    public static final Logger LOGGER = LoggerFactory.getLogger("Better Experience");

    public static ResourceLocation space(String location){
        return ResourceLocation.fromNamespaceAndPath(Better_experience.MODID, location);
    }

    public static ResourceLocation space(String modid, String location){
        return ResourceLocation.fromNamespaceAndPath(modid, location);
    }

    public Better_experience() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();


        ModItems.register(modEventBus);

        ModTabs.TABS.register(modEventBus);
        ModAttachments.init();
        ModPayloads.init();
        ModDataMaps.init();
        ModBlocks.register(modEventBus);
        ModMenus.TYPES.register(modEventBus);
        ModDataComponentTypes.init();
        WoodenArrowRecipe.TYPES.register(modEventBus);
        WoodenArrowRecipe.SERIALIZERS.register(modEventBus);

        if (ConfluenceHelper.isLoaded()) {
            MinecraftForge.EVENT_BUS.register(new ConfluenceEvents());
            MinecraftForge.EVENT_BUS.register(new ConfluenceAmmoEvents());
            MinecraftForge.EVENT_BUS.register(new PotionBagQuickUse());
        }
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, CommonConfig.init(new ForgeConfigSpec.Builder()));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, ClientConfig.init(new ForgeConfigSpec.Builder()));
        }

    }

}
