package org.confluence.better_experience.client.gui.container;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import org.confluence.better_experience.menu.AutoFishMenu;

public class AutoFishScreen extends ContainerScreen {
    private static final ResourceLocation CHEST_TEXTURE =
        ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

    private final AutoFishMenu fishingMenu;
    private Button toggle;

    public AutoFishScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        fishingMenu = (AutoFishMenu) menu;
    }

    private static boolean running(AutoFishMenu.Status status) {
        return status == AutoFishMenu.Status.RUNNING || status == AutoFishMenu.Status.WAITING;
    }

    @Override
    protected void init() {
        super.init();
        toggle = addRenderableWidget(Button.builder(Component.empty(), button -> {
                if (minecraft.gameMode != null) {
                    int action = running(fishingMenu.status()) ? AutoFishMenu.STOP : AutoFishMenu.START;
                    minecraft.gameMode.handleInventoryButtonClick(fishingMenu.containerId, action);
                }
            })
            .bounds(leftPos + 118, topPos + 3, 51, 13).build());
        refreshControls();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshControls();
    }

    private void refreshControls() {
        var status = fishingMenu.status();
        boolean running = running(status);
        toggle.visible = status != AutoFishMenu.Status.PENDING;
        toggle.active = running || status == AutoFishMenu.Status.READY;
        toggle.setMessage(Component.translatable(running ? "better_experience.autofish.stop" : "better_experience.autofish.start"));
        if (toggle.visible) toggle.setTooltip(Tooltip.create(Component.translatable(status.translationKey())));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        if (fishingMenu.showEquipment()) {
            for (int index = 0; index < AutoFishMenu.EQUIPMENT_COUNT; index++) {
                var slot = menu.getSlot(AutoFishMenu.EQUIPMENT_MENU_START + index);
                if (slot.isActive()) {
                    graphics.blit(CHEST_TEXTURE, leftPos + slot.x - 1, topPos + slot.y - 1, 7, 17, 18, 18);
                }
            }
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        String slotKey = null;
        for (int index = 0; index < AutoFishMenu.EQUIPMENT_COUNT; index++) {
            var slot = menu.getSlot(AutoFishMenu.EQUIPMENT_MENU_START + index);
            if (slot.isActive() && !slot.hasItem() && isHovering(slot.x, slot.y, 16, 16, mouseX, mouseY)) {
                slotKey = switch (index) {
                    case 0 -> "rod";
                    case 1 -> "bait";
                    default -> "accessory";
                };
                break;
            }
        }
        if (slotKey != null) {
            graphics.renderTooltip(font, Component.translatable("better_experience.autofish.slot." + slotKey), mouseX, mouseY);
        }
    }
}
