package org.confluence.better_experience.event;

import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.init.ModBlocks;
import org.confluence.better_experience.init.ModDataMaps;
import org.confluence.better_experience.init.ModItems;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.module.fluidstaff.FluidStaffHandler;
import org.confluence.better_experience.module.worldoptions.PortableBuffStations;
import org.confluence.better_experience.networks.NetworkHandler;
import org.confluence.better_experience.networks.s2c.ClientBoundConfigPacket;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.common.component.ModRarity;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Better_experience.MODID)
public class ModEvent {
    @SubscribeEvent
    public static void registerDataMaps(RegisterDataMapTypesEvent event) {
        event.register(PortableBuffStations.EFFECTS);
        event.register(ModDataMaps.BOSS_BAG_STAGE);
        event.register(ModDataMaps.AMMO_SAVER_THRESHOLD);
        event.register(ModDataMaps.PERMANENT_POTION_THRESHOLD);
        event.register(ModDataMaps.PET_PROTECTION);
    }

    @SubscribeEvent
    public static void registerPayloadHandlers(RegisterPayloadHandlersEvent event) {
        NetworkHandler.register(event);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void modifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        if (OptionalMod.MAGIC_LIB.isLoaded()) {
            event.modify(ModItems.POTION_BAG, builder -> builder.set(ConfluenceMagicLib.MOD_RARITY.get(), ModRarity.ORANGE));
            event.modify(ModItems.MAGIC_BOOM_STAFF, builder -> builder.set(ConfluenceMagicLib.MOD_RARITY.get(), ModRarity.YELLOW));
            event.modify(ModItems.STAR_BOOM_STAFF, builder -> builder.set(ConfluenceMagicLib.MOD_RARITY.get(), ModRarity.CYAN));
            event.modify(ModBlocks.AUTO_FISH_BLOCK, builder -> builder.set(ConfluenceMagicLib.MOD_RARITY.get(), ModRarity.BLUE));

        }
    }

    @SubscribeEvent
    public static void registerConfig(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == CommonConfig.SPEC) {
            if (ServerLifecycleHooks.getCurrentServer() != null) {
                ClientBoundConfigPacket.syncAll();
            }
        }

    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new FluidStaffHandler(stack), ModItems.FLUID_STAFF.get());
        if (OptionalMod.CONFLUENCE.isLoaded()) {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, ModBlocks.AUTO_SELL_BLOCK_ENTITY.get(),
                (machine, side) -> machine.automation);
        }
        List<Block> supportBlocks = new ArrayList<>();
        supportBlocks.add(ModBlocks.AUTO_FISH_BLOCK.get());

        event.registerBlock(Capabilities.ItemHandler.BLOCK, (level, pos, state, blockEntity, side) -> {
            if (blockEntity instanceof WorldlyContainer container) {
                return new SidedInvWrapper(container, side);
            }
            return null;
        }, supportBlocks.toArray(new Block[0]));
    }

}
