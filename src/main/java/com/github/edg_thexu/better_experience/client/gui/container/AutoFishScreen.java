package com.github.edg_thexu.better_experience.client.gui.container;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.menu.AutoFishMenu;
import com.github.edg_thexu.better_experience.networks.s2c.FishingFilterSnapshotPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class AutoFishScreen extends ContainerScreen {
    private static final ResourceLocation CHEST_TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    static final ResourceLocation EQUIPMENT_TEXTURE = Better_experience.space("textures/gui/container/auto_fish.png");

    private final AutoFishMenu fishingMenu;
    private Button toggle;
    private FishingFilterScreen filter;
    private Rect2i filterArea;
    private Button filterButton;
    private boolean filterRequested;
    private ResourceLocation pendingExclusion;

    public AutoFishScreen(ChestMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        fishingMenu = (AutoFishMenu) menu;
        if (AutoFishMenu.equipmentEnabled()) {
            imageHeight = 248;
            inventoryLabelY = 154;
            titleLabelY = 5;
        }
    }

    private static boolean running(AutoFishMenu.Status status) {
        return status == AutoFishMenu.Status.RUNNING || status == AutoFishMenu.Status.WAITING;
    }

    @Override
    protected void init() {
        super.init();
        filterArea = null;
        if (filter != null) {
            int panelWidth = FishingFilterScreen.WIDTH;
            leftPos = Math.max(0, (width - imageWidth - panelWidth - 2) / 2);
            int panelX = leftPos + imageWidth + 2;
            filterArea = new Rect2i(panelX, topPos, panelWidth, FishingFilterScreen.HEIGHT);
            filter.init(panelX, topPos);
        }
        boolean equipped = AutoFishMenu.equipmentEnabled();
        toggle = addRenderableWidget(Button.builder(Component.empty(), button -> {
                if (minecraft.gameMode != null) {
                    int action = running(fishingMenu.status()) ? AutoFishMenu.STOP : AutoFishMenu.START;
                    minecraft.gameMode.handleInventoryButtonClick(fishingMenu.containerId, action);
                }
            })
            .bounds(leftPos + (equipped ? 141 : 118), topPos + (equipped ? 7 : 3), equipped ? 13 : 51, 13).build());
        filterButton = addRenderableWidget(Button.builder((equipped ? Component.literal(filter == null ? ">" : "<") : FishingFilterScreen.text("button")).copy()
            .withColor(filter == null ? 0xFFFFFF : 0xAAFFAA), button -> {
            if (filter == null) openFilter(null);
            else closeFilter();
        }).bounds(leftPos + (equipped ? 156 : 70), topPos + (equipped ? 7 : 3), equipped ? 13 : 46, 13).build());
        filterButton.setTooltip(Tooltip.create(FishingFilterScreen.text("button")));
        refreshControls();
    }

    <T extends AbstractWidget> T widget(T widget) {
        return addRenderableWidget(widget);
    }

    public List<Rect2i> extraAreas() {
        return filterArea == null ? List.of() : List.of(filterArea);
    }

    @Nullable
    public Rect2i exclusionDropArea() {
        return filter != null && filter.canAddExclusion() ? filter.exclusionGrid() : null;
    }

    public void excludeDraggedItem(ItemStack stack) {
        if (!stack.isEmpty() && filter != null && filter.canAddExclusion()) {
            filter.exclude(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        }
    }

    void closeFilter() {
        if (filter != null && !filter.saving()) {
            filter = null;
            rebuildWidgets();
        }
    }

    void reportConflict() {
        minecraft.player.displayClientMessage(FishingFilterScreen.text("changed"), false);
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (filter != null) {
            if (key == 256) {
                closeFilter();
                return true;
            }
            if (key != 258 && filter.handleSearchKey(key, scanCode, modifiers)) return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double vertical) {
        if (filter != null && filter.contains(x, y) && vertical != 0) {
            filter.scroll(vertical > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(x, y, vertical);
    }

    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        return (filter == null || !filter.contains(x, y)) && super.hasClickedOutside(x, y, left, top, button);
    }

    private boolean openFilter(ResourceLocation item) {
        if (filter != null && item != null) {
            filter.exclude(item);
            return true;
        }
        if (minecraft.gameMode == null || filterRequested) return false;
        filterRequested = true;
        pendingExclusion = item;
        minecraft.gameMode.handleInventoryButtonClick(menu.containerId, AutoFishMenu.OPEN_FILTER);
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (filter != null && filter.contains(mouseX, mouseY)) {
            super.mouseClicked(mouseX, mouseY, button);
            return true;
        }
        if (filter != null) setFocused(null);
        if (button == 2 && hoveredSlot != null && hoveredSlot.index < AutoFishMenu.CATCH_SLOTS
            && hoveredSlot.hasItem() && isHovering(hoveredSlot.x, hoveredSlot.y, 16, 16, mouseX, mouseY)) {
            return openFilter(BuiltInRegistries.ITEM.getKey(hoveredSlot.getItem().getItem()));
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    protected List<Component> getTooltipFromContainerItem(ItemStack stack) {
        var lines = super.getTooltipFromContainerItem(stack);
        if (hoveredSlot == null || hoveredSlot.index >= AutoFishMenu.CATCH_SLOTS) return lines;
        var withShortcut = new ArrayList<>(lines);
        withShortcut.add(FishingFilterScreen.text("shortcut"));
        return withShortcut;
    }

    public static void receiveFilter(FishingFilterSnapshotPacket packet) {
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.containerMenu.containerId != packet.containerId()) return;
        if (minecraft.screen instanceof AutoFishScreen screen && screen.filterRequested
            && packet.result() == FishingFilterSnapshotPacket.Result.OPEN) {
            screen.filterRequested = false;
            var item = screen.pendingExclusion;
            screen.pendingExclusion = null;
            screen.filter = new FishingFilterScreen(screen, screen.fishingMenu, packet);
            screen.rebuildWidgets();
            if (item != null) screen.filter.exclude(item);
        } else if (minecraft.screen instanceof AutoFishScreen screen && screen.filter != null) {
            screen.filter.receive(packet);
        }
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        refreshControls();
    }

    private void refreshControls() {
        filterButton.active = !filterRequested && (filter == null || !filter.saving());
        var status = fishingMenu.status();
        boolean running = running(status);
        toggle.visible = status != AutoFishMenu.Status.PENDING;
        toggle.active = running || status == AutoFishMenu.Status.READY;
        Component action = Component.translatable(running ? "better_experience.autofish.stop" : "better_experience.autofish.start");
        toggle.setMessage(AutoFishMenu.equipmentEnabled() ? Component.literal(running ? "■" : "▶") : action);
        if (toggle.visible)
            toggle.setTooltip(Tooltip.create(action.copy().append("\n").append(Component.translatable(status.translationKey()))));
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (filter != null) filter.render(graphics);
        if (AutoFishMenu.equipmentEnabled()) {
            graphics.blit(EQUIPMENT_TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 512, 512);
            if (running(fishingMenu.status())) graphics.drawString(font,
                font.plainSubstrByWidth(Component.translatable(fishingMenu.status().translationKey()).getString(), 98),
                leftPos + 65, topPos + 24, 0x285C31, false);
            return;
        }
        // 原版箱子会重新居中背景，展开筛选栏时需要与槽位共用同一原点。
        int storageHeight = 17 + menu.getRowCount() * 18;
        graphics.blit(CHEST_TEXTURE, leftPos, topPos, 0, 0, imageWidth, storageHeight);
        graphics.blit(CHEST_TEXTURE, leftPos, topPos + storageHeight, 0, 126, imageWidth, 96);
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
