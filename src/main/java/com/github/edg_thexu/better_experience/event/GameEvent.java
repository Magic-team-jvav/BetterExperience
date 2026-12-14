package com.github.edg_thexu.better_experience.event;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.mixed.IFishingHook;
import com.github.edg_thexu.better_experience.module.ammochain.AmmoChainManager;
import com.github.edg_thexu.better_experience.module.autopotion.ForbiddenConfig;
import com.github.edg_thexu.better_experience.module.boomstaff.ExplodeManager;
import com.github.edg_thexu.better_experience.module.fluidstaff.FluidStaffManager;
import com.github.edg_thexu.better_experience.module.spacestaff.SpacePlacementManager;
import com.github.edg_thexu.better_experience.module.voidstaff.VoidStaffManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingGetProjectileEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = Better_experience.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public class GameEvent {
    @SubscribeEvent
    public static void reload(AddReloadListenerEvent event) {
        event.addListener(ForbiddenConfig.getInstance());
    }

    @SubscribeEvent
    public static void selectAmmo(LivingGetProjectileEvent event) {
        if (event.getEntity() instanceof Player player) {
            event.setProjectileItemStack(AmmoChainManager.projectile(player, event.getProjectileWeaponItemStack(), event.getProjectileItemStack()));
        }
    }

    @SubscribeEvent
    public static void serverStopped(ServerStoppedEvent event) {
        ExplodeManager.getInstance().clear();
        SpacePlacementManager.getInstance().clear();
        FluidStaffManager.getInstance().clear();
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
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
    public static void itemFished(ItemFishedEvent event){

        FishingHook hook = event.getHookEntity();
        IFishingHook ihook = (IFishingHook)hook;
        Level level = event.getHookEntity().level();
        if(ihook.betterExperience$isSimulation() && level instanceof ServerLevel serverLevel){
            List<ItemStack> items = event.getDrops();
            // 取消原版收回物品
            ihook.betterExperience$setItems(items);
            event.setCanceled(true);
        }

    }

}
