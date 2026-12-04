package org.confluence.better_experience.client.gui.container;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.better_experience.menu.PotionBagMenu;
import org.confluence.better_experience.networks.c2s.ServerBoundPacketC2S;

public class PotionBagScreen extends ContainerScreen {
    private final PotionBagMenu bagMenu;
    private Button previous;
    private Button next;
    private Button collect;

    public PotionBagScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        bagMenu = (PotionBagMenu) menu;
    }

    @Override
    protected void init() {
        super.init();
        previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> action(0))
            .bounds(leftPos + 64, topPos + 3, 12, 13).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), button -> action(1))
            .bounds(leftPos + 108, topPos + 3, 12, 13).build());
        collect = addRenderableWidget(Button.builder(Component.empty(), button -> action(2))
            .bounds(leftPos + 122, topPos + 3, 47, 13).build());
        addRenderableWidget(Button.builder(Component.translatable("better_experience.gui.fast_storage"),
                button -> PacketDistributor.sendToServer(new ServerBoundPacketC2S(4)))
            .bounds(leftPos + 110, topPos + inventoryLabelY - 2, 59, 12).build());
        containerTick();
    }

    private void action(int action) {
        if (minecraft != null && minecraft.gameMode != null)
            minecraft.gameMode.handleInventoryButtonClick(bagMenu.containerId, action);
    }

    @Override
    protected void containerTick() {
        previous.active = bagMenu.page() > 0;
        next.active = bagMenu.page() + 1 < bagMenu.pages();
        collect.setMessage(Component.translatable(bagMenu.autoCollect() ? "better_experience.potion_bag.collect_on" : "better_experience.potion_bag.collect_off"));
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawCenteredString(font, Component.literal((bagMenu.page() + 1) + "/" + bagMenu.pages()),
            92, 5, 0x404040);
        // 显示用的物品堆只有一个物品，数量另外绘制。
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        for (int i = 0; i < PotionBagMenu.PAGE_SIZE; i++) {
            int count = bagMenu.quantity(i);
            if (count <= 0) continue;
            var slot = bagMenu.getSlot(i);
            if (!bagMenu.effectEnabled(i)) {
                graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, 0xA0202020);
                graphics.renderOutline(slot.x - 1, slot.y - 1, 18, 18, 0xFF9C5555);
            }
            String label = count >= 1_000_000 ? count / 1_000_000 + "m" : count >= 10_000 ? count / 1_000 + "k" : Integer.toString(count);
            graphics.drawString(font, label, slot.x + 17 - font.width(label), slot.y + 9, 0xFFFFFF, true);
        }
        graphics.pose().popPose();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (hoveredSlot != null && hoveredSlot.index < PotionBagMenu.PAGE_SIZE && hoveredSlot.hasItem() && bagMenu.getCarried().isEmpty()) {
            var lines = new java.util.ArrayList<>(getTooltipFromContainerItem(hoveredSlot.getItem()));
            lines.add(Component.translatable("better_experience.potion_bag.quantity", bagMenu.quantity(hoveredSlot.index)));
            boolean enabled = bagMenu.effectEnabled(hoveredSlot.index);
            lines.add(Component.translatable(enabled ? "better_experience.potion_bag.effect_on" : "better_experience.potion_bag.effect_off")
                .withColor(enabled ? 0x77DD88 : 0xDD8888));
            lines.add(Component.translatable("better_experience.potion_bag.toggle_help").withColor(0xAAAAAA));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        } else renderTooltip(graphics, mouseX, mouseY);
    }
}
