package com.github.edg_thexu.better_experience.client.gui.container;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.menu.ShimmerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class ShimmerScreen extends AbstractContainerScreen<ShimmerMenu> {
    private static final ResourceLocation TEXTURE = Better_experience.space("textures/gui/container/shimmer.png");

    private Button convertOne;
    private Button convertAll;
    private boolean requestedSingle;

    public ShimmerScreen(ShimmerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 238;
        inventoryLabelY = 145;
    }

    @Override
    protected void init() {
        super.init();
        convertOne = action("convert_one", 7, 43, ShimmerMenu.CONVERT_ONE);
        convertAll = action("convert", 52, 43, ShimmerMenu.CONVERT_ALL);
    }

    private Button action(String key, int x, int width, int action) {
        Component label = Component.translatable("better_experience.shimmer." + key);
        return addRenderableWidget(Button.builder(label, button -> send(action))
            .bounds(leftPos + x, topPos + 129, width, 14).tooltip(Tooltip.create(label)).build());
    }

    private void send(int action) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        String label = !menu.isPreview() ? "better_experience.shimmer.output"
            : menu.isSinglePreview() ? "better_experience.shimmer.preview_one" : "better_experience.shimmer.preview";
        Component status = Component.translatable(label);
        graphics.drawString(font, status, imageWidth - 8 - font.width(status), 5, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        convertOne.active = convertAll.active = menu.isPreview();
        if (!menu.isPreview()) requestedSingle = false;
        super.render(graphics, mouseX, mouseY, partialTick);
        if (menu.isPreview()) {
            boolean single = convertOne.isHoveredOrFocused() && !convertAll.isHovered();
            if (single != requestedSingle) {
                requestedSingle = single;
                send(single ? ShimmerMenu.PREVIEW_ONE : ShimmerMenu.PREVIEW_ALL);
            }
        }
        renderTooltip(graphics, mouseX, mouseY);
    }
}
