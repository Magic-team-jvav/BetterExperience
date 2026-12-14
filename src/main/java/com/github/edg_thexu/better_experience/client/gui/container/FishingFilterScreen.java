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
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("textures/gui/demo_background.png");
    private static final ResourceLocation CHEST = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final Category[] CATEGORIES = AutoFishMenu.equipmentEnabled() ? Category.values()
        : new Category[]{Category.FISH, Category.GEAR, Category.JUNK, Category.OTHER};
    private static final int GRID_ROWS = 3;
    private final AutoFishScreen parent;
    private final Map<FishingExclusionRule, List<ItemStack>> ruleIcons = new HashMap<>();
    private final Font font;
    private int width;
    private int height;
    private int gridY;
    private int columns;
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

    void init(int left, int top, int width, int height) {
        this.left = left;
        this.top = top;
        this.width = width;
        this.height = height;
        gridY = top + height - 94;
        columns = (width - 12) / 18;
        entries = new Button[columns * GRID_ROWS];
        int perRow = CATEGORIES.length / 2;
        int stride = (width - 12) / perRow;
        int rowHeight = (height - 160) / 2;
        for (int i = 0; i < CATEGORIES.length; i++) {
            Category category = CATEGORIES[i];
            ItemStack icon = icon(category);
            categoryButtons[i] = parent.widget(new Button(left + 8 + i % perRow * stride,
                top + 22 + i / perRow * rowHeight, stride - 3, rowHeight - 3, text(category.key()), button -> {
                saved = false;
                draft = draft.toggle(category);
                refreshControls();
            }, supplier -> supplier.get()) {
                @Override
                protected void renderWidget(GuiGraphics g, int mx, int my, float partial) {
                    boolean keep = draft.keeps(category);
                    int state = !keep ? 0 : isHoveredOrFocused() ? 2 : 1;
                    g.blitNineSliced(WIDGETS_LOCATION, getX(), getY(), getWidth(), getHeight(), TEXTURE_BORDER_X, TEXTURE_BORDER_Y,
                        TEXTURE_WIDTH, TEXTURE_HEIGHT, 0, TEXTURE_Y_OFFSET + state * TEXTURE_HEIGHT);
                    int center = getX() + getWidth() / 2;
                    int contentY = getY() + (getHeight() - 27) / 2;
                    g.renderItem(icon, center - 8, contentY);
                    g.drawCenteredString(font, font.plainSubstrByWidth(getMessage().getString(), getWidth() - 2),
                        center, contentY + 18, keep ? 0xFFFFFF : 0xFF9999);
                    if (!keep) g.drawString(font, "x", getX() + getWidth() - 8, getY() + 2, 0xFF9999);
                }
            });
        }
        search = parent.widget(new LiveSearchBox(font, left + 8, gridY - 21, width - 54, 16,
            text("search"), query, value -> {
            query = value;
            first = 0;
            rebuildResults();
        }));
        search.setMaxLength(FishingExclusionRule.MAX_LENGTH);
        search.setHint(text("search"));
        search.setTooltip(Tooltip.create(text("search_help")));
        ruleButton = parent.widget(Button.builder(text("rule"), button -> {
            draft = draft.toggleRule(typedRule);
            saved = false;
            search.setValue("");
        }).bounds(left + width - 43, gridY - 21, 35, 16).build());
        for (int i = 0; i < entries.length; i++) {
            int index = i;
            entries[i] = parent.widget(new Button(gridX(i), gridY + i / columns * 18, 18, 18, Component.empty(), button -> {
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
                        g.renderOutline(getX(), getY(), 18, 18, isHoveredOrFocused() ? 0xFFFFFFFF : 0xFFFF7777);
                }
            });
        }
        int bottom = top + height - 23;
        reset = parent.widget(Button.builder(text("reset"), button -> {
            saved = false;
            draft = FishingCatchFilter.DEFAULT;
            rebuildResults();
        }).bounds(left + 7, bottom, width - 90, 15).build());
        previous = parent.widget(Button.builder(Component.literal("<"), button -> scroll(-1))
            .bounds(left + width / 2 - 43, gridY + GRID_ROWS * 18 + 2, 16, 14).build());
        next = parent.widget(Button.builder(Component.literal(">"), button -> scroll(1))
            .bounds(left + width / 2 + 27, gridY + GRID_ROWS * 18 + 2, 16, 14).build());
        cancel = parent.widget(Button.builder(Component.translatable("gui.cancel"), button -> parent.closeFilter())
            .bounds(left + width - 80, bottom, 35, 15).build());
        apply = parent.widget(Button.builder(text("apply"), button -> {
            saving = true;
            saved = false;
            refreshControls();
            PortPacketDistributor.sendToServer(new FishingFilterApplyPacket(menu.containerId, revision, draft));
        }).bounds(left + width - 42, bottom, 35, 15).build());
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
        return left + (width - columns * 18) / 2 + i % columns * 18;
    }

    Rect2i exclusionGrid() {
        return new Rect2i(gridX(0), gridY, columns * 18, GRID_ROWS * 18);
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
        ruleButton.setTooltip(Tooltip.create(text(ruleQuery && typedRule == null ? "invalid_rule" : "rule_help")));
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
        return x >= left && x < left + width && y >= top && y < top + height;
    }

    void render(GuiGraphics g) {
        g.blitNineSliced(BACKGROUND, left, top, width, height, 4, 248, 166, 0, 0);
        g.fill(left + 4, top + 4, left + width - 4, top + height - 4, 0xFF303030);
        g.drawString(font, text("title"), left + 8, top + 8, 0xFFFFFF);
        int discarded = 0;
        for (Category category : CATEGORIES) if (!draft.keeps(category)) discarded++;
        Component state = text("discard").copy().append(" " + discarded);
        g.drawString(font, state, left + width - 8 - font.width(state), top + 8, 0xFF9999);
        g.drawString(font, text("excluded_items"), left + 8, gridY - 34, 0xFFFFFF);
        String count = Integer.toString(draft.excludedItems().size() + draft.rules().size());
        g.drawString(font, count, left + width - 8 - font.width(count), gridY - 34, 0xFFFFFF);
        for (int i = 0; i < entries.length; i++)
            g.blit(CHEST, gridX(i), gridY + i / columns * 18, 7, 17, 18, 18);
        if (pages() > 1) g.drawCenteredString(font, (first / entries.length + 1) + "/" + pages(),
            left + width / 2, gridY + GRID_ROWS * 18 + 5, 0xFFFFFF);
        else if (results.isEmpty())
            g.drawCenteredString(font, text(query.isBlank() ? "empty" : ruleQuery && typedRule == null ? "invalid_rule" : "no_results"),
                left + width / 2, gridY + GRID_ROWS * 18 + 5, 0xCCCCCC);
    }
}
