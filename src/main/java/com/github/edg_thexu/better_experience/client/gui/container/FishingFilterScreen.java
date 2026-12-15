package com.github.edg_thexu.better_experience.client.gui.container;

import com.github.edg_thexu.better_experience.client.gui.SearchText;
import com.github.edg_thexu.better_experience.client.gui.widget.LiveSearchBox;
import com.github.edg_thexu.better_experience.menu.AutoFishMenu;
import com.github.edg_thexu.better_experience.module.autofish.FishingCatchFilter;
import com.github.edg_thexu.better_experience.module.autofish.FishingCatchFilter.Category;
import com.github.edg_thexu.better_experience.module.autofish.FishingExclusionRule;
import com.github.edg_thexu.better_experience.networks.c2s.FishingFilterApplyPacket;
import com.github.edg_thexu.better_experience.networks.s2c.FishingFilterSnapshotPacket;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.mesdag.portlib.network.PortPacketDistributor;

import java.util.*;

final class FishingFilterScreen {
    static final int WIDTH = 112;
    static final int HEIGHT = 214;
    private static final int COLUMNS = 5;
    private static final int SLOT_SIZE = 18;
    private static final Category[] CATEGORIES = AutoFishMenu.equipmentEnabled() ? Category.values()
        : new Category[]{Category.FISH, Category.GEAR, Category.JUNK, Category.OTHER};
    private static final int GRID_ROWS = 6;
    private final AutoFishScreen parent;
    private final Map<FishingExclusionRule, List<ItemStack>> ruleIcons = new HashMap<>();
    private final Font font;
    private int gridY;
    private LiveSearchBox search;
    private final AutoFishMenu menu;
    private final Button[] categoryButtons = new Button[CATEGORIES.length];
    private Button[] entries;
    private List<CatchItem> catalog;
    private FishingCatchFilter initial;
    private FishingCatchFilter draft;
    private List<CatchItem> results = List.of();
    private int revision;
    private int first;
    private int left;
    private int top;
    private boolean saving;
    private String query = "";
    private Button apply;
    private Button ruleButton;
    private FishingExclusionRule typedRule;
    private boolean ruleQuery;
    private boolean saved;
    private Button reset;
    private Button cancel;
    private Button previous;
    private Button next;

    private record CatchItem(ResourceLocation id, ItemStack icon, Component name, String searchName,
                             FishingExclusionRule rule) {
        private static CatchItem from(ResourceLocation id) {
            var item = BuiltInRegistries.ITEM.getOptional(id);
            ItemStack stack = item.map(value -> value.getDefaultInstance()).orElse(ItemStack.EMPTY);
            Component label = stack.isEmpty() ? Component.literal(id.toString()) : stack.getHoverName();
            return new CatchItem(id, stack, label, label.getString().toLowerCase(Locale.ROOT), null);
        }
    }

    FishingFilterScreen(AutoFishScreen parent, AutoFishMenu menu, FishingFilterSnapshotPacket packet) {
        font = net.minecraft.client.Minecraft.getInstance().font;
        this.parent = parent;
        this.menu = menu;
        revision = packet.revision();
        initial = packet.filter();
        draft = initial;
    }

    static Component text(String key, Object... arguments) {
        return Component.translatable("better_experience.autofish.filter." + key, arguments);
    }

    void init(int left, int top) {
        this.left = left;
        this.top = top;
        gridY = top + 85;
        entries = new Button[COLUMNS * GRID_ROWS];
        int perRow = CATEGORIES.length / 2;
        int stride = (WIDTH - 14 + 2) / perRow;
        int buttonWidth = stride - 2;
        int startX = left + (WIDTH - (perRow * stride - 2)) / 2;
        for (int i = 0; i < CATEGORIES.length; i++) {
            Category category = CATEGORIES[i];
            ItemStack icon = icon(category);
            categoryButtons[i] = parent.widget(new Button(startX + i % perRow * stride,
                top + 18 + i / perRow * 20, buttonWidth, 18, text(category.key()), button -> {
                saved = false;
                draft = draft.toggle(category);
                refreshControls();
            }, supplier -> supplier.get()) {
                @Override
                public void renderString(GuiGraphics g, Font font, int color) {
                    g.renderItem(icon, getX() + (getWidth() - 16) / 2, getY() + (getHeight() - 16) / 2);
                    // 保留原版按钮的悬停边框，丢弃时只压暗内部和图标，仍可点击恢复。
                    if (!draft.keeps(category)) {
                        g.fill(getX() + 1, getY() + 1, getX() + getWidth() - 1, getY() + getHeight() - 1, 200, 0x88000000);
                    }
                }
            });
        }
        search = parent.widget(new LiveSearchBox(font, left + 10, top + 73, 80, 9,
            text("search"), query, value -> {
            query = value;
            first = 0;
            rebuildResults();
        }));
        search.setBordered(false);
        search.setMaxLength(FishingExclusionRule.MAX_LENGTH);
        search.setHint(text("search"));
        search.setTooltip(Tooltip.create(text("search_help")));
        ruleButton = parent.widget(new Button(left + 94, top + 71, 11, 11, text("rule"), button -> {
            draft = draft.toggleRule(typedRule);
            saved = false;
            search.setValue("");
        }, supplier -> supplier.get()) {
            @Override
            protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                sprite(g, getX(), getY(), isHoveredOrFocused() && active ? 302 : 290, 24, 11, 11);
                if (typedRule != null && draft.rules().contains(typedRule)) {
                    g.drawString(font, "-", getX() + 3, getY() + 2, 0xFFFFFF, false);
                } else {
                    sprite(g, getX(), getY(), 377, 0, 11, 11);
                }
            }
        });

        for (int i = 0; i < entries.length; i++) {
            int index = i;
            entries[i] = parent.widget(new Button(gridX(i), gridY + i / COLUMNS * SLOT_SIZE, SLOT_SIZE, SLOT_SIZE, Component.empty(), button -> {
                saved = false;
                CatchItem item = results.get(first + index);
                draft = item.rule() != null ? draft.toggleRule(item.rule())
                    : draft.withExcluded(item.id(), !draft.excludedItems().contains(item.id()));
                rebuildResults();
            }, supplier -> supplier.get()) {
                @Override
                protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                    CatchItem item = results.get(first + index);
                    ItemStack icon = item.rule() == null ? item.icon() : ruleIcon(item.rule());
                    if (icon.isEmpty()) g.drawString(font, "?", getX() + 6, getY() + 5, 0xFFFFFF);
                    else g.renderItem(icon, getX() + 1, getY() + 1);
                    if (isHoveredOrFocused() || !query.isBlank() && draft.excludedItems().contains(item.id()))
                        g.renderOutline(getX(), getY(), getWidth(), 18, isHoveredOrFocused() ? 0xFFFFFFFF : 0xFFFF7777);
                }
            });
        }
        int bottom = top + 196;
        reset = parent.widget(Button.builder(text("reset"), button -> {
            saved = false;
            draft = FishingCatchFilter.DEFAULT;
            rebuildResults();
        }).bounds(left + 7, bottom, 31, 13).build());
        previous = parent.widget(Button.builder(Component.literal("<"), button -> scroll(-1))
            .bounds(left + 61, top + 58, 12, 11).build());
        next = parent.widget(Button.builder(Component.literal(">"), button -> scroll(1))
            .bounds(left + 93, top + 58, 12, 11).build());
        cancel = parent.widget(Button.builder(Component.translatable("gui.cancel"), button -> parent.closeFilter())
            .bounds(left + 41, bottom, 31, 13).build());
        apply = parent.widget(Button.builder(text("apply"), button -> {
            saving = true;
            saved = false;
            refreshControls();
            PortPacketDistributor.sendToServer(new FishingFilterApplyPacket(menu.containerId, revision, draft));
        }).bounds(left + 74, bottom, 31, 13).build());
        rebuildResults();
    }

    private static ItemStack icon(Category category) {
        return switch (category) {
            case FISH -> Items.COD.getDefaultInstance();
            case GEAR -> Items.FISHING_ROD.getDefaultInstance();
            case JUNK -> Items.BOWL.getDefaultInstance();
            case OTHER -> Items.BONE.getDefaultInstance();
            case CRATE, ACCESSORY -> BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("confluence",
                category == Category.CRATE ? "golden_crate" : "tackle_box")).getDefaultInstance();
        };
    }

    private int gridX(int i) {
        return left + (WIDTH - COLUMNS * SLOT_SIZE) / 2 + i % COLUMNS * SLOT_SIZE;
    }

    Rect2i exclusionGrid() {
        return new Rect2i(gridX(0), gridY, COLUMNS * SLOT_SIZE, GRID_ROWS * SLOT_SIZE);
    }

    boolean canAddExclusion() {
        return !saving && draft.excludedItems().size() < FishingCatchFilter.MAX_EXCLUDED_ITEMS;
    }

    void exclude(ResourceLocation item) {
        if (saving) return;
        saved = false;
        draft = draft.withExcluded(item, true);
        search.setValue("");
        rebuildResults();
        first = Math.max(0, results.stream().map(CatchItem::id).toList().indexOf(item)) / entries.length * entries.length;
        refreshControls();
    }

    private ItemStack ruleIcon(FishingExclusionRule rule) {
        List<ItemStack> icons = ruleIcons.computeIfAbsent(rule, key -> BuiltInRegistries.ITEM.stream()
            .map(item -> item.getDefaultInstance())
            .filter(stack -> !stack.isEmpty() && key.matches(stack, BuiltInRegistries.ITEM.getKey(stack.getItem())))
            .toList());
        if (icons.isEmpty()) return ItemStack.EMPTY;
        return icons.get((int) (Util.getMillis() / 750 % icons.size()));
    }

    private void rebuildResults() {
        ruleIcons.keySet().retainAll(draft.rules());
        String input = query.strip();
        String needle = input.toLowerCase(Locale.ROOT);
        String pinyin = SearchText.compact(needle);
        ruleQuery = input.startsWith("#") || input.startsWith("/");
        typedRule = ruleQuery ? FishingExclusionRule.parse(input) : null;
        List<CatchItem> matches = new ArrayList<>();
        if (needle.isEmpty()) {
            draft.rules().stream().sorted(Comparator.comparing(FishingExclusionRule::source)).forEach(rule ->
                matches.add(new CatchItem(null, ItemStack.EMPTY, Component.literal(rule.source()), "", rule)));
        }
        for (ResourceLocation id : draft.excludedItems().stream().sorted().toList()) {
            CatchItem item = CatchItem.from(id);
            if (matches(item, needle, pinyin)) matches.add(item);
        }
        if (!needle.isEmpty()) {
            if (catalog == null) catalog = BuiltInRegistries.ITEM.keySet().stream().map(CatchItem::from)
                .filter(item -> !item.icon().isEmpty())
                .sorted(Comparator.comparing(CatchItem::searchName).thenComparing(CatchItem::id)).toList();
            for (CatchItem item : catalog) {
                if (!draft.excludedItems().contains(item.id()) && matches(item, needle, pinyin)) matches.add(item);
            }
        }
        results = List.copyOf(matches);
        scroll(0);
    }

    private boolean matches(CatchItem item, String query, String pinyin) {
        if (ruleQuery) return typedRule != null && typedRule.matches(item.icon(), item.id());
        return item.id().toString().contains(query) || SearchText.of(item.searchName()).matches(query, pinyin);
    }

    void scroll(int delta) {
        first = net.minecraft.util.Mth.clamp(first / entries.length + delta, 0, pages() - 1) * entries.length;
        refreshControls();
    }

    private void refreshControls() {
        for (int i = 0; i < CATEGORIES.length; i++) {
            Category category = CATEGORIES[i];
            Button button = categoryButtons[i];
            button.setTooltip(Tooltip.create(text(category.key()).copy().append(" · ").append(text(draft.keeps(category) ? "keep" : "discard"))));
            button.active = !saving;
        }
        for (int row = 0; row < entries.length; row++) {
            Button button = entries[row];
            button.visible = first + row < results.size();
            if (!button.visible) continue;
            CatchItem item = results.get(first + row);
            boolean excluded = item.rule() != null || draft.excludedItems().contains(item.id());
            button.setMessage(text(excluded ? "remove" : "exclude"));
            button.active = !saving && (excluded || draft.excludedItems().size() < FishingCatchFilter.MAX_EXCLUDED_ITEMS);
            Component label = item.id() == null ? item.name() : item.name().copy().append("\n").append(item.id().toString());
            button.setTooltip(Tooltip.create(label.copy().append("\n")
                .append(button.active || saving ? text(excluded ? "remove" : "exclude") : text("limit", FishingCatchFilter.MAX_EXCLUDED_ITEMS))));
        }
        previous.visible = next.visible = results.size() > entries.length;
        previous.active = first > 0;
        next.active = first + entries.length < results.size();
        boolean existingRule = typedRule != null && draft.rules().contains(typedRule);
        ruleButton.active = !saving && typedRule != null && (existingRule || draft.rules().size() < FishingCatchFilter.MAX_RULES);
        ruleButton.setMessage(text(existingRule ? "remove" : "rule"));
        ruleButton.setTooltip(Tooltip.create(text(existingRule ? "remove" : ruleQuery && typedRule == null ? "invalid_rule" : "rule_help")));
        apply.setMessage(text(saved ? "saved" : "apply"));
        apply.active = !saving && !draft.equals(initial);
        reset.active = !saving && !draft.equals(FishingCatchFilter.DEFAULT);
        cancel.active = !saving;
    }

    void receive(FishingFilterSnapshotPacket packet) {
        if (!saving || packet.containerId() != menu.containerId || packet.result() == FishingFilterSnapshotPacket.Result.OPEN)
            return;
        saving = false;
        revision = packet.revision();
        initial = packet.filter();
        draft = initial;
        saved = packet.result() == FishingFilterSnapshotPacket.Result.SAVED;
        if (!saved) parent.reportConflict();
        rebuildResults();
    }

    private int pages() {
        return Math.max(1, (results.size() + entries.length - 1) / entries.length);
    }

    boolean saving() {
        return saving;
    }

    boolean handleSearchKey(int key, int scanCode, int modifiers) {
        if (!search.isFocused()) return false;
        search.keyPressed(key, scanCode, modifiers);
        return true;
    }

    boolean contains(double x, double y) {
        return x >= left && x < left + WIDTH && y >= top && y < top + HEIGHT;
    }

    private static void sprite(GuiGraphics g, int x, int y, int u, int v, int width, int height) {
        g.blit(AutoFishScreen.EQUIPMENT_TEXTURE, x, y, u, v, width, height, 512, 512);
    }

    void render(GuiGraphics g) {
        // 侧栏底图的第二列偏宽，保留原边框，复用主面板连续的标准槽位。
        sprite(g, left, top, 177, 0, WIDTH, HEIGHT);
        int gridHeight = GRID_ROWS * SLOT_SIZE;
        g.fill(left + 7, gridY, left + WIDTH - 7, gridY + gridHeight, 0xFFC6C6C6);
        sprite(g, gridX(0), gridY, 7, 45, COLUMNS * SLOT_SIZE, gridHeight);
        sprite(g, left + 7, top + 71, 290, search.isFocused() ? 12 : 0, 86, 11);
        g.drawString(font, text("title"), left + 7, top + 6, 0x404040, false);
        int discarded = 0;
        for (Category category : CATEGORIES) if (!draft.keeps(category)) discarded++;
        Component state = text("discard").copy().append(" " + discarded);
        g.drawString(font, state, left + 105 - font.width(state), top + 6, 0x883333, false);
        Component label = text("excluded_items");
        g.drawString(font, font.plainSubstrByWidth(label.getString(), pages() > 1 ? 53 : 96), left + 7, top + 60, 0x404040, false);
        if (pages() > 1) {
            String page = Integer.toString(first / entries.length + 1);
            g.drawString(font, page, left + 83 - font.width(page) / 2, top + 60, 0x404040, false);
        } else if (!query.isBlank() && results.isEmpty()) {
            g.drawCenteredString(font, text(ruleQuery && typedRule == null ? "invalid_rule" : "no_results"), left + WIDTH / 2, gridY + 50, 0xFFFFFF);
        }
    }
}
