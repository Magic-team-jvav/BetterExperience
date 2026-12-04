package org.confluence.better_experience.client.event;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.StaffKeyMappings;
import org.confluence.better_experience.client.StaffSelectionHandler;
import org.confluence.better_experience.client.buffer.AABBBuffer;
import org.confluence.better_experience.client.gui.SettingsHomeScreen;
import org.confluence.better_experience.client.gui.SpaceShapeWheelScreen;
import org.confluence.better_experience.client.gui.VoidStaffWheelScreen;
import org.confluence.better_experience.client.gui.container.PotionBagScreen;
import org.confluence.better_experience.client.gui.hud.SpaceStaffHud;
import org.confluence.better_experience.client.voidstaff.VoidStaffClient;
import org.confluence.better_experience.client.voidstaff.VoidStaffRenderer;
import org.confluence.better_experience.init.ModAttachments;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.item.ShapeSelectionStaff;
import org.confluence.mod.client.gui.container.ExtraInventoryScreen;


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
    public static void staffTick(ClientTickEvent.Post event) {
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
        if (VoidStaffClient.scroll(event.getScrollDeltaY()) || StaffSelectionHandler.scroll(event.getScrollDeltaY()))
            event.setCanceled(true);
    }

    @SubscribeEvent
    public static void useStaff(InputEvent.MouseButton.Pre event) {
        if (event.getAction() == 1 && (VoidStaffClient.mouseClicked(event.getButton()) || StaffSelectionHandler.mouseClicked(event.getButton()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void closeScreen(ScreenEvent.Closing event) {
        if ((OptionalMod.CONFLUENCE.isLoaded() && event.getScreen() instanceof ExtraInventoryScreen)
            || event.getScreen() instanceof PotionBagScreen) {
            if (Minecraft.getInstance().player != null) {
                Minecraft.getInstance().player.getData(ModAttachments.AUTO_POTION).sync(true);
            }
        }
    }
}
