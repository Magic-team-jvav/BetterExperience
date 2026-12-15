package com.github.edg_thexu.better_experience.client.gui.container;

import com.github.edg_thexu.better_experience.menu.WoodenArrowMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class WoodenArrowScreen extends AbstractContainerScreen<WoodenArrowMenu> {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");

    public WoodenArrowScreen(WoodenArrowMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, 70);
        graphics.fill(leftPos + 6, topPos + 17, leftPos + 170, topPos + 70, 0xffc6c6c6);
        for (int x : new int[]{27, 49, 71, 130}) {
            graphics.blit(BACKGROUND, leftPos + x - 1, topPos + 46, 7, 17, 18, 18);
        }
        graphics.drawString(font, "→", leftPos + 101, topPos + 51, 0x404040, false);
        graphics.blit(BACKGROUND, leftPos, topPos + 70, 0, 126, imageWidth, 96);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
