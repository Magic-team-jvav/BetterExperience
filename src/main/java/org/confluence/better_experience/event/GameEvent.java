package org.confluence.better_experience.event;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.mixed.IFishingHook;
import org.confluence.better_experience.module.autopotion.ForbiddenConfig;
import org.confluence.better_experience.module.boomstaff.ExplodeManager;
import org.confluence.better_experience.module.fluidstaff.FluidStaffManager;
import org.confluence.better_experience.module.spacestaff.SpacePlacementManager;
import org.confluence.better_experience.module.voidstaff.VoidStaffManager;

import java.util.List;

@EventBusSubscriber(modid = Better_experience.MODID)
public class GameEvent {

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        ExplodeManager.getInstance().clear();
        SpacePlacementManager.getInstance().clear();
        FluidStaffManager.getInstance().clear();
    }

    @SubscribeEvent
    public static void serverTick(ServerTickEvent.Post event) {
        ExplodeManager.getInstance().tickHandle();
        SpacePlacementManager.getInstance().tick();
        FluidStaffManager.getInstance().tick();

    }

    @SubscribeEvent
    public static void voidStaffLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            VoidStaffManager.synchronize(player);
        }
    }

    @SubscribeEvent
    public static void voidStaffRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) VoidStaffManager.synchronize(player);
    }

    @SubscribeEvent
    public static void voidStaffDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            VoidStaffManager.synchronize(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void itemFished(ItemFishedEvent event) {

        FishingHook hook = event.getHookEntity();
        IFishingHook ihook = (IFishingHook) hook;
        Level level = event.getHookEntity().level();
        if (ihook.betterExperience$isSimulation() && level instanceof ServerLevel serverLevel) {
            List<ItemStack> items = event.getDrops();
            ihook.betterExperience$setItems(items);
            event.setCanceled(true);
        }

    }

    @SubscribeEvent
    public static void addReloadListener(AddReloadListenerEvent event) {
        event.addListener(ForbiddenConfig.getInstance());

    }


}
