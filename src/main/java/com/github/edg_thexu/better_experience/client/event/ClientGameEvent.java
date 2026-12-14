package com.github.edg_thexu.better_experience.client.event;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.client.StaffKeyMappings;
import com.github.edg_thexu.better_experience.client.StaffSelectionHandler;
import com.github.edg_thexu.better_experience.client.buffer.AABBBuffer;
import com.github.edg_thexu.better_experience.client.gui.SettingsHomeScreen;
import com.github.edg_thexu.better_experience.client.gui.SpaceShapeWheelScreen;
import com.github.edg_thexu.better_experience.client.gui.VoidStaffWheelScreen;
import com.github.edg_thexu.better_experience.client.gui.hud.SpaceStaffHud;
import com.github.edg_thexu.better_experience.client.voidstaff.VoidStaffClient;
import com.github.edg_thexu.better_experience.client.voidstaff.VoidStaffRenderer;
import com.github.edg_thexu.better_experience.item.ShapeSelectionStaff;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;


@EventBusSubscriber(modid = Better_experience.MODID, value = Dist.CLIENT)
public class ClientGameEvent {

    @SubscribeEvent
    public static void renderLevelStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            AABBBuffer.getInstance().render(event);
            VoidStaffRenderer.render(event);
        }
    }

    @SubscribeEvent
    public static void staffTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        StaffSelectionHandler.tick();
        VoidStaffClient.tick();
        var game = Minecraft.getInstance();
        while (StaffKeyMappings.WORLD_OPTIONS.consumeClick()) {
            if (game.level != null && game.player != null && game.screen == null) {
                ModList.get().getModContainerById(Better_experience.MODID)
                    .ifPresent(container -> game.setScreen(new SettingsHomeScreen(container, null)));
            }
        }
        while (StaffKeyMappings.SPACE_SETTINGS.consumeClick()) {
            if (game.screen != null || game.player == null) continue;
            if (VoidStaffClient.active()) {
                game.setScreen(new VoidStaffWheelScreen());
            } else if (game.player.getMainHandItem().getItem() instanceof ShapeSelectionStaff) {
                game.setScreen(SpaceShapeWheelScreen.forHeldStaff(
                    game.player.getInventory().selected, game.player.getMainHandItem()));
            }
        }
    }

    @SubscribeEvent
    public static void renderSpaceStaffPreview(RenderGuiEvent.Post event) {
        SpaceStaffHud.render(event.getGuiGraphics());
        VoidStaffClient.hud(event.getGuiGraphics());
    }

    @SubscribeEvent
    public static void adjustStaffSelection(InputEvent.MouseScrollingEvent event) {
        if (VoidStaffClient.scroll(event.getScrollDelta()) || StaffSelectionHandler.scroll(event.getScrollDelta()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void useStaff(InputEvent.MouseButton.Pre event) {
        if (event.getAction() == 1 && (VoidStaffClient.mouseClicked(event.getButton()) || StaffSelectionHandler.mouseClicked(event.getButton()))) {
            event.setCanceled(true);
        }
    }

}
