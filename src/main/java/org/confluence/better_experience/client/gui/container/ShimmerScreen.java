package org.confluence.better_experience.client.gui.container;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.confluence.better_experience.menu.ShimmerMenu;

public final class ShimmerScreen extends AbstractContainerScreen<ShimmerMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

    private Button convertOne;
    private Button convertAll;
    private boolean requestedSingle;

    public ShimmerScreen(ShimmerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 234;
        inventoryLabelY = 140;
    }

    @Override
    protected void init() {
        super.init();
        convertOne = addRenderableWidget(Button.builder(Component.translatable("better_experience.shimmer.convert_one"),
            button -> send(ShimmerMenu.CONVERT_ONE)).bounds(leftPos + 50, topPos + 21, 57, 18).build());
        convertAll = addRenderableWidget(Button.builder(Component.translatable("better_experience.shimmer.convert"),
            button -> send(ShimmerMenu.CONVERT_ALL)).bounds(leftPos + 111, topPos + 21, 57, 18).build());
    }

    private void send(int action) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, 17);
        for (int y = 17; y < 61; y += 11) graphics.blit(TEXTURE, leftPos, topPos + y, 0, 4, imageWidth, 11);
        graphics.blit(TEXTURE, leftPos, topPos + 61, 0, 17, imageWidth, 72);
        graphics.blit(TEXTURE, leftPos, topPos + 133, 0, 5, imageWidth, 5);
        graphics.blit(TEXTURE, leftPos, topPos + 138, 0, 125, imageWidth, 96);
        graphics.blit(TEXTURE, leftPos + 7, topPos + 21, 7, 17, 18, 18);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        String label = !menu.isPreview() ? "better_experience.shimmer.output"
            : menu.isSinglePreview() ? "better_experience.shimmer.preview_one" : "better_experience.shimmer.preview";
        graphics.drawString(font, Component.translatable(label),
            8, 50, 0x404040, false);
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
