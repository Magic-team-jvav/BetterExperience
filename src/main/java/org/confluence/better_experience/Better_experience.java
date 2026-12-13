package org.confluence.better_experience;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.init.*;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.intergration.confluence.ConfluenceAmmoEvents;
import org.confluence.better_experience.intergration.confluence.ConfluenceEvents;
import org.confluence.better_experience.module.potionbag.PotionBagQuickUse;
import org.confluence.better_experience.module.worldoptions.WoodenArrowRecipe;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


@Mod(Better_experience.MODID)
public class Better_experience {
    public static final String MODID = "better_experience";

    public static final Logger LOGGER = LoggerFactory.getLogger("Better Experience");

    public static ResourceLocation space(String location) {
        return ResourceLocation.fromNamespaceAndPath(Better_experience.MODID, location);
    }

    public static ResourceLocation space(String modid, String location) {
        return ResourceLocation.fromNamespaceAndPath(modid, location);
    }

    public Better_experience(IEventBus modEventBus, ModContainer modContainer) {


        modContainer.registerConfig(ModConfig.Type.COMMON, CommonConfig.init());
        ModItems.register(modEventBus);

        ModTabs.TABS.register(modEventBus);
        ModAttachments.TYPES.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModMenus.TYPES.register(modEventBus);
        WoodenArrowRecipe.TYPES.register(modEventBus);
        WoodenArrowRecipe.SERIALIZERS.register(modEventBus);
        ModDataComponentTypes.TYPES.register(modEventBus);

        if (OptionalMod.CONFLUENCE.isLoaded()) {
            NeoForge.EVENT_BUS.register(new ConfluenceAmmoEvents());
            NeoForge.EVENT_BUS.register(new ConfluenceEvents());
            NeoForge.EVENT_BUS.register(new PotionBagQuickUse());
        }
    }

}
