package com.github.edg_thexu.better_experience.client.gui;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.client.gui.widget.LiveSearchBox;
import com.github.edg_thexu.better_experience.data.component.AmmoChainSettings;
import com.github.edg_thexu.better_experience.menu.AmmoChainMenu;
import com.github.edg_thexu.better_experience.module.ammochain.AmmoChainManager;
import com.github.edg_thexu.better_experience.networks.c2s.AmmoChainSettingsPacketC2S;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import org.lwjgl.glfw.GLFW;
import org.mesdag.portlib.network.PortPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

// 界面槽位只展示配置样本，实际弹药保存在玩家物品栏。
public final class AmmoChainScreen extends AbstractContainerScreen<AmmoChainMenu> {
    private static final int PANEL_WIDTH = 176;
    private static final int PANEL_HEIGHT = 198;
    private static final int CHAMBERS_PER_PAGE = 6;
    private static final int GRID_COLUMNS = 6;
    private static final int GRID_ROWS = 3;
    private static final int SLOT_SIZE = 18;
    private static final ResourceLocation TEXTURE = Better_experience.space("textures/gui/container/ammo_chain.png");
    private AmmoChainSettings settings;
    private List<AmmoChoice> ammunition = List.of();
    private List<AmmoChoice> results = List.of();
    private final List<ChamberButton> chambers = new ArrayList<>();
    private final List<AmmoButton> ammoButtons = new ArrayList<>();
    private int selectedIndex;
    private int chamberPage;
    private int left;
    private int top;
    private int ammoRow;
    private String query = "";
    private boolean changingCount;
    private EditBox count;
    private EditBox searchField;
    private Button enabled;
    private Button previous;
    private Button next;
    private Button save;

    private record AmmoChoice(ItemStack sample, String name, String id) {
    }

    public AmmoChainScreen(AmmoChainMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = PANEL_WIDTH;
        imageHeight = PANEL_HEIGHT + AmmoChainMenu.INVENTORY_GAP;
        inventoryLabelY = 116;
        settings = menu.settings();
    }

    private static Component text(String key, Object... arguments) {
        return Component.translatable("better_experience.ammo_chain." + key, arguments);
    }

    @Override
    protected void init() {
        super.init();
        left = leftPos;
        top = topPos;
        chambers.clear();
        ammoButtons.clear();
        for (int index = 0; index < CHAMBERS_PER_PAGE; index++) {
            int localIndex = index;
            chambers.add(addRenderableWidget(new ChamberButton(left + 7 + index * SLOT_SIZE, top + 16,
                button -> selectChamber(chamberPage * CHAMBERS_PER_PAGE + localIndex))));
        }
        previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> changeChamberPage(-1))
            .bounds(left + 119, top + 19, 14, 13).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), button -> changeChamberPage(1))
            .bounds(left + 154, top + 19, 14, 13).build());
        enabled = addRenderableWidget(Button.builder(Component.empty(), button -> {
            settings = settings.withEnabled(!settings.enabled());
            updateControls();
        }).bounds(left + 119, top + 4, 49, 13).build());
        count = addRenderableWidget(new EditBox(font, left + 131, top + 51, 24, 13, text("shots")) {
            @Override
            public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                if (isFocused()) super.renderWidget(graphics, mouseX, mouseY, partialTick);
                else
                    graphics.drawString(font, getValue(), left + 143 - font.width(getValue()) / 2, top + 53, 0x404040, false);
            }
        });
        count.setBordered(false);
        count.setTextColor(0x404040);
        count.setMaxLength(4);
        count.setFilter(value -> value.isEmpty() || value.chars().allMatch(Character::isDigit));
        count.setResponder(this::changeCount);
        addRenderableWidget(Button.builder(Component.literal("-"), button -> adjustCount(-1))
            .bounds(left + 119, top + 51, 11, 13).build());
        addRenderableWidget(Button.builder(Component.literal("+"), button -> adjustCount(1))
            .bounds(left + 156, top + 51, 12, 13).build());
        searchField = addRenderableWidget(new LiveSearchBox(font, left + 11, top + 44, 100, 13,
            text("search"), query, value -> {
            query = value;
            ammoRow = 0;
            filterAmmunition();
        }));
        searchField.setBordered(false);
        searchField.setHint(text("search"));
        searchField.setTooltip(Tooltip.create(Component.translatable("better_experience.space.search_help")));
        for (int row = 0; row < GRID_ROWS; row++) {
            for (int column = 0; column < GRID_COLUMNS; column++) {
                int index = row * GRID_COLUMNS + column;
                ammoButtons.add(addRenderableWidget(new AmmoButton(left + 7 + column * SLOT_SIZE,
                    top + 58 + row * SLOT_SIZE, SLOT_SIZE,
                    button -> {
                        int result = ammoRow * GRID_COLUMNS + index;
                        if (result < results.size()) chooseAmmo(results.get(result).sample());
                    })));
            }
        }
        save = addRenderableWidget(Button.builder(text("save"), button -> save())
            .bounds(left + 119, top + 69, 49, 16).build());
        refreshAmmunition();
        selectChamber(selectedIndex);
    }

    private int pageCount() {
        return (settings.entries().size() + CHAMBERS_PER_PAGE - 1) / CHAMBERS_PER_PAGE;
    }

    private void changeChamberPage(int delta) {
        chamberPage = Math.floorMod(chamberPage + delta, pageCount());
        selectChamber(chamberPage * CHAMBERS_PER_PAGE);
    }

    private void selectChamber(int index) {
        selectedIndex = Mth.clamp(index, 0, settings.entries().size() - 1);
        chamberPage = selectedIndex / CHAMBERS_PER_PAGE;
        changingCount = true;
        count.setValue(Integer.toString(settings.entries().get(selectedIndex).shots()));
        changingCount = false;
        updateControls();
    }

    private void chooseAmmo(ItemStack ammo) {
        if (hasShiftDown()) {
            var current = settings.entries().get(selectedIndex);
            settings = settings.withEntry(selectedIndex, new AmmoChainSettings.Entry(ammo, current.shots()));
            updateControls();
            return;
        }
        int index = settings.entries().size();
        while (index > 0 && settings.entries().get(index - 1).isEmpty()) index--;
        if (index >= AmmoChainSettings.MAX_SLOTS) return;
        if (index == settings.entries().size()) settings = settings.addSlot();
        settings = settings.withEntry(index, new AmmoChainSettings.Entry(ammo, 1));
        selectChamber(index);
    }

    private int hoveredChamber(double x, double y) {
        for (int i = 0; i < chambers.size(); i++) {
            if (chambers.get(i).isMouseOver(x, y)) return chamberPage * CHAMBERS_PER_PAGE + i;
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int chamber = hoveredChamber(x, y);
        if (button == 1 && chamber >= 0 && !settings.entries().get(chamber).isEmpty()) {
            var entries = new ArrayList<>(settings.entries());
            entries.remove(chamber);
            while (entries.size() < AmmoChainSettings.MIN_SLOTS) entries.add(AmmoChainSettings.Entry.EMPTY);
            settings = new AmmoChainSettings(entries, settings.enabled());
            selectChamber(chamber);
            return true;
        }
        if (getFocused() instanceof EditBox field && !field.isMouseOver(x, y)) setFocused(null);
        if (button == 0 && menu.getCarried().isEmpty()) {
            for (var slot : menu.slots) {
                if (isHovering(slot.x, slot.y, 16, 16, x, y) && AmmoChainManager.isAmmo(slot.getItem())) {
                    chooseAmmo(slot.getItem());
                    return true;
                }
            }
        }
        return super.mouseClicked(x, y, button);
    }

    private int enteredCount() {
        String value = count.getValue();
        if (value.isEmpty()) return 0;
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private void changeCount(String value) {
        if (changingCount) return;
        int shots = enteredCount();
        if (shots > 0 && shots <= AmmoChainSettings.MAX_SHOTS) {
            var current = settings.entries().get(selectedIndex);
            settings = settings.withEntry(selectedIndex, new AmmoChainSettings.Entry(current.ammo(), shots));
        }
        updateControls();
    }

    private void adjustCount(int delta) {
        int shots = enteredCount();
        if (shots < 1) shots = settings.entries().get(selectedIndex).shots();
        count.setValue(Integer.toString(Mth.clamp(shots + delta * (hasShiftDown() ? 10 : 1), 1, AmmoChainSettings.MAX_SHOTS)));
    }

    private void updateControls() {
        int start = chamberPage * CHAMBERS_PER_PAGE;
        int visible = Math.min(CHAMBERS_PER_PAGE, settings.entries().size() - start);
        for (int localIndex = 0; localIndex < chambers.size(); localIndex++) {
            var button = chambers.get(localIndex);
            button.visible = localIndex < visible;
            if (!button.visible) continue;
            int index = start + localIndex;
            button.entry = settings.entries().get(index);
            button.icon = button.entry.ammo();
            button.selected = index == selectedIndex;
            button.setMessage(text("slot", index + 1));
            button.setTooltip(Tooltip.create(text("slot_details", index + 1,
                button.icon.isEmpty() ? text("empty") : button.icon.getHoverName(), button.entry.shots()).copy().append("\n").append(text("chamber_help"))));
        }
        int pageCount = pageCount();
        previous.visible = next.visible = pageCount > 1;
        enabled.setMessage(text(settings.enabled() ? "enabled" : "disabled"));
        enabled.setTooltip(Tooltip.create(text("enabled_help")));
        save.active = enteredCount() > 0 && enteredCount() <= AmmoChainSettings.MAX_SHOTS;
        updateAmmoButtons();
    }

    private void refreshAmmunition() {
        if (minecraft.level == null) return;
        var defaults = BuiltInRegistries.ITEM.stream()
            .filter(item -> item != Items.TIPPED_ARROW)
            .map(item -> item.getDefaultInstance());
        var potionArrows = minecraft.level.registryAccess().lookupOrThrow(Registries.POTION).listElements()
            .filter(potion -> potion.value() != Potions.EMPTY)
            .map(potion -> PotionUtils.setPotion(new ItemStack(Items.TIPPED_ARROW), potion.value()));
        ammunition = java.util.stream.Stream.concat(defaults, potionArrows)
            .filter(AmmoChainManager::isAmmo)
            .filter(stack -> stack.isItemEnabled(minecraft.level.enabledFeatures()))
            .map(stack -> new AmmoChoice(stack, stack.getHoverName().getString().toLowerCase(Locale.ROOT),
                BuiltInRegistries.ITEM.getKey(stack.getItem()).toString()))
            .sorted(java.util.Comparator.comparing(AmmoChoice::name).thenComparing(AmmoChoice::id))
            .toList();
        filterAmmunition();
    }

    private void filterAmmunition() {
        var search = SpaceBlockSearch.parse(query);
        results = ammunition.stream().filter(choice -> search.matches(choice.name(), choice.id())).toList();
        updateAmmoButtons();
    }

    private void updateAmmoButtons() {
        var selected = settings.entries().get(selectedIndex).ammo();
        ammoRow = net.minecraft.util.Mth.clamp(ammoRow, 0, maxAmmoRow());
        for (int index = 0; index < ammoButtons.size(); index++) {
            var button = ammoButtons.get(index);
            int result = ammoRow * GRID_COLUMNS + index;
            button.choice = result < results.size() ? results.get(result) : null;
            button.active = button.choice != null;
            button.selected = button.choice != null && ItemStack.isSameItemSameTags(button.choice.sample(), selected);
            button.setMessage(button.choice == null ? Component.empty() : button.choice.sample().getHoverName());
        }
    }

    private int maxAmmoRow() {
        return Math.max(0, (results.size() + GRID_COLUMNS - 1) / GRID_COLUMNS - GRID_ROWS);
    }

    private void save() {
        if (!save.active) return;
        PortPacketDistributor.sendToServer(new AmmoChainSettingsPacketC2S(menu.containerId, settings));
        onClose();
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_TAB) return true;
        if (searchField.isFocused() && key != GLFW.GLFW_KEY_ESCAPE
            && minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(key, scanCode))) {
            searchField.keyPressed(key, scanCode, modifiers);
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double vertical) {
        if (vertical == 0) return super.mouseScrolled(mouseX, mouseY, vertical);
        int delta = vertical > 0 ? -1 : 1;
        int chamber = hoveredChamber(mouseX, mouseY);
        if (chamber >= 0 && !settings.entries().get(chamber).isEmpty()) {
            selectChamber(chamber);
            adjustCount(-delta);
            return true;
        }
        if (mouseX >= left + 7 && mouseX < left + 115) {
            if (mouseY >= top + 16 && mouseY < top + 34 && pageCount() > 1) {
                changeChamberPage(delta);
                return true;
            }
            if (mouseY >= top + 58 && mouseY < top + 112) {
                ammoRow = net.minecraft.util.Mth.clamp(ammoRow + delta, 0, maxAmmoRow());
                updateAmmoButtons();
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, vertical);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int inventoryTop = 114;
        graphics.blit(TEXTURE, left, top, 0, 0, PANEL_WIDTH, inventoryTop);
        graphics.blit(TEXTURE, left, top + inventoryTop, PANEL_WIDTH, AmmoChainMenu.INVENTORY_GAP,
            0, 114, PANEL_WIDTH, 1, 256, 256);
        graphics.blit(TEXTURE, left, top + inventoryTop + AmmoChainMenu.INVENTORY_GAP, 0, inventoryTop,
            PANEL_WIDTH, PANEL_HEIGHT - inventoryTop);
        graphics.drawString(font, title, left + 8, top + 5, 0x404040, false);
        if (pageCount() > 1) {
            String page = Integer.toString(chamberPage + 1);
            graphics.drawString(font, page, left + 144 - font.width(page) / 2, top + 22, 0x404040, false);
        }
        Component shots = text("shots");
        graphics.drawString(font, shots, left + 143 - font.width(shots) / 2, top + 39, 0x404040, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0x404040, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        if (results.isEmpty()) {
            graphics.drawCenteredString(font, text("no_ammo"), left + 61, top + 80, 0xFFFFFF);
        }
        renderTooltip(graphics, mouseX, mouseY);
        for (var button : ammoButtons) {
            if (button.choice != null && button.isMouseOver(mouseX, mouseY)) {
                graphics.renderTooltip(font, List.of(button.choice.sample().getHoverName(), text("choose_help")), java.util.Optional.empty(), mouseX, mouseY);
                break;
            }
        }
    }

    private final class ChamberButton extends Button {
        private AmmoChainSettings.Entry entry;
        private ItemStack icon = ItemStack.EMPTY;
        private boolean selected;

        private ChamberButton(int x, int y, OnPress onPress) {
            super(x, y, SLOT_SIZE, SLOT_SIZE, Component.empty(), onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY();
            if (selected || isHoveredOrFocused()) {
                graphics.renderOutline(x, y, SLOT_SIZE, SLOT_SIZE, selected ? 0xFFFFFFFF : 0xFFDDDDDD);
            }
            if (!icon.isEmpty()) graphics.renderItem(icon, x + 1, y + 1);
            graphics.renderItemDecorations(font, icon, x + 1, y + 1, Integer.toString(entry.shots()));
        }
    }

    private final class AmmoButton extends Button {
        private AmmoChoice choice;
        private boolean selected;

        private AmmoButton(int x, int y, int size, OnPress onPress) {
            super(x, y, size, size, Component.empty(), onPress, DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY();
            int size = getWidth();
            int iconOffset = (size - 16) / 2;
            if (selected || active && isHoveredOrFocused())
                graphics.renderOutline(x, y, size, size, selected ? 0xFF7ED7F2 : 0xFFB4C6CF);
            if (choice != null) {
                graphics.renderItem(choice.sample(), x + iconOffset, y + iconOffset);
            }
        }
    }
}
