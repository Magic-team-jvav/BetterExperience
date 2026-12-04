package org.confluence.better_experience.client.gui.container;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.better_experience.menu.AutoFishMenu;
import org.confluence.better_experience.networks.c2s.ServerBoundPacketC2S;

public class AutoFishScreen extends ContainerScreen {
    private static final ResourceLocation CHEST_TEXTURE =
        ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

    private final AutoFishMenu fishingMenu;
    private Button toggle;

    public AutoFishScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        fishingMenu = (AutoFishMenu) menu;
    }

    private boolean active() {
        return fishingMenu.state() != 0;
    }

    private Component toggleLabel() {
        return Component.translatable(active() ? "better_experience.autofish.stop" : "better_experience.autofish.start");
    }

    private Component status() {
        if (fishingMenu.state() == 2) return Component.translatable("better_experience.autofish.running");
        if (fishingMenu.state() == 1) return Component.translatable("better_experience.autofish.waiting");
        return Component.translatable(fishingMenu.readiness().translationKey());
    }

    @Override
    protected void init() {
        super.init();
        toggle = addRenderableWidget(Button.builder(toggleLabel(), button ->
                PacketDistributor.sendToServer(new ServerBoundPacketC2S(active() ? 2 : 1)))
            .bounds(leftPos + 118, topPos + 3, 51, 13).build());
        refreshControls();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshControls();
    }

    private void refreshControls() {
        toggle.setMessage(toggleLabel());
        toggle.active = active() || fishingMenu.readiness() == AutoFishMenu.Readiness.READY;
        toggle.setTooltip(Tooltip.create(status()));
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
