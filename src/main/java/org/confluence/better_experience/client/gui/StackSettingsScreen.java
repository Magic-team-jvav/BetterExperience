package org.confluence.better_experience.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.CreativeModeTabSearchRegistry;
import net.neoforged.neoforge.common.Tags;
import org.confluence.better_experience.module.worldoptions.ExpandedStacking;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.confluence.better_experience.module.worldoptions.WorldOptions.Feature;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

final class StackSettingsScreen extends Screen {
    private static final int ROW_HEIGHT = 23;
    private final Screen parent;
    private final boolean editable;
    private final Consumer<WorldOptions.Values> save;
    private final List<net.minecraft.client.gui.components.AbstractWidget> rowFields = new ArrayList<>();
    private static ItemIndex cachedIndex;
    private ItemIndex index;
    private List<SettingsHomeScreen.SearchText> pinyinIndex = List.of();
    private List<Entry> matches = List.of();
    private WorldOptions.Values draft;
    private String query = "";
    private Group group;
    private List<Group> visibleGroups = List.of();
    private Button grouping;
    private int page;
    private int rows;
    private int left;
    private int top;
    private int panelWidth;
    private Button previous;
    private Button next;
    private Button done;
    private int footer;

    StackSettingsScreen(Screen parent, WorldOptions.Values draft, boolean editable, Consumer<WorldOptions.Values> save) {
        super(text("title"));
        this.parent = parent;
        this.draft = draft;
        this.editable = editable;
        this.save = save;
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("better_experience.stack_settings." + key, args);
    }

    @Override
    protected void init() {
        var language = Language.getInstance();
        var connection = minecraft.getConnection();
        if (cachedIndex == null || cachedIndex.language != language || cachedIndex.connection != connection) {
            cachedIndex = ItemIndex.create(language, connection);
        }
        if (index != cachedIndex) {
            index = cachedIndex;
            pinyinIndex = index.pinyin.getNow(List.of());
        }
        rowFields.clear();
        rows = Math.clamp((height - 119) / ROW_HEIGHT, 1, 8);
        panelWidth = Math.min(320, width - 16);
        left = (width - panelWidth) / 2;
        top = Math.max(16, (height - (rows * ROW_HEIGHT + 90)) / 2);

        int switchWidth = 80;
        addRenderableWidget(Button.builder(enabledLabel(), button -> {
            draft = draft.with(Feature.EXPANDED_STACKS, !draft.enabled(Feature.EXPANDED_STACKS));
            button.setMessage(enabledLabel());
        }).bounds(left + panelWidth - switchWidth, top, switchWidth, 20).build()).active = editable;
        var search = addRenderableWidget(new EditBox(font, left, top + 1, panelWidth - switchWidth - 6, 18, text("search")));
        search.setMaxLength(128);
        search.setHint(text("search"));
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            page = 0;
            rebuildRows();
        });
        grouping = addRenderableWidget(Button.builder(Component.empty(), button -> {
            if (group != null) group = null;
            page = 0;
            rebuildRows();
        }).bounds(left, top + 22, 142, 20).build());
        addRenderableWidget(Button.builder(text("bulk"), button -> minecraft.setScreen(new BulkScreen()))
            .bounds(left + panelWidth - 94, top + 22, 94, 20).build()).active = editable;
        footer = rowTop(rows) + 5;
        previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1))
            .bounds(left, footer, 22, 20).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1))
            .bounds(left + 64, footer, 22, 20).build());
        done = addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> {
            if (editable) save.accept(draft);
            onClose();
        }).bounds(left + panelWidth - 78, footer, 78, 20).build());
        rebuildRows();
    }

    private EditBox numberBox(int x, int y, Component label, int current, Component hint, IntConsumer update) {
        var field = addRenderableWidget(new EditBox(font, x, y, 54, 18, label));
        field.setMaxLength(4);
        field.setFilter(value -> value.chars().allMatch(character -> character >= '0' && character <= '9'));
        field.setHint(hint);
        field.setValue(current == 0 ? "" : Integer.toString(current));
        field.setEditable(editable);
        field.setTooltip(Tooltip.create(text("limit_hint", ExpandedStacking.MAX_COUNT)));
        field.setResponder(value -> update.accept(value.isEmpty() ? 0 : Integer.parseInt(value)));
        return field;
    }

    private void update(ExpandedStacking.Limits limits) {
        draft = draft.withStackLimits(limits);
        done.active = limits.valid();
    }

    private void rebuildRows() {
        String term = query.strip().toLowerCase(Locale.ROOT);
        boolean browsingGroups = term.isEmpty() && group == null;
        visibleGroups = browsingGroups ? index.mods : List.of();
        grouping.visible = term.isEmpty() && group != null;
        grouping.setMessage(group == null ? Component.empty() : text("group_back", group.label));
        if (browsingGroups) {
            matches = List.of();
        } else if (term.isEmpty()) {
            matches = group.entries;
        } else {
            String pinyin = term.replace(" ", "");
            var filtered = new ArrayList<Entry>();
            for (int i = 0; i < index.entries.size(); i++) {
                var entry = index.entries.get(i);
                if (entry.id.toString().contains(term) || entry.searchName.contains(term)
                    || !pinyinIndex.isEmpty() && pinyinIndex.get(i).matches(term, pinyin)) {
                    filtered.add(entry);
                }
            }
            matches = filtered;
        }
        page = Math.min(page, pages() - 1);
        if (rowFields.contains(getFocused())) setFocused(null);
        rowFields.forEach(this::removeWidget);
        rowFields.clear();
        int start = page * rows;
        for (int index = start; index < Math.min(visibleGroups.size(), start + rows); index++) {
            var source = visibleGroups.get(index);
            rowFields.add(addRenderableWidget(Button.builder(text("group_row", source.label, source.entries.size()), button -> {
                group = source;
                page = 0;
                rebuildRows();
            }).bounds(left + 4, rowTop(index - start) + 2, panelWidth - 8, 19).build()));
        }
        for (int index = start; index < Math.min(matches.size(), start + rows); index++) {
            var entry = matches.get(index);
            var label = entry.stack.getHoverName();
            int current = draft.stackLimits().overrides().getOrDefault(entry.id, 0);
            rowFields.add(numberBox(left + panelWidth - 58, rowTop(index - start) + 2, label, current, Component.literal(Integer.toString(draft.stackLimits().bulkLimit() == 0
                    ? entry.original : draft.stackLimits().bulkLimit())),
                value -> update(draft.stackLimits().withOverride(entry.id, value))));
        }
        footer = rowTop(Math.max(1, rowFields.size())) + 7;
        previous.setY(footer);
        next.setY(footer);
        done.setY(footer);
        previous.visible = next.visible = pages() > 1;
        previous.active = page > 0;
        next.active = page + 1 < pages();
        done.active = draft.valid();
    }

    private int pages() {
        return Math.max(1, (Math.max(matches.size(), visibleGroups.size()) + rows - 1) / rows);
    }

    private int rowTop(int row) {
        return top + 46 + row * ROW_HEIGHT;
    }

    private void changePage(int delta) {
        page = Math.clamp(page + delta, 0, pages() - 1);
        rebuildRows();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pages() > 1 && scrollY != 0 && mouseX >= left && mouseX < left + panelWidth && mouseY >= rowTop(0) && mouseY < rowTop(rows)) {
            changePage(scrollY > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private Component enabledLabel() {
        return text("enabled", Component.translatable(draft.enabled(Feature.EXPANDED_STACKS) ? "options.on" : "options.off"));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top - 13, 0xFFFFFF);
        Entry hovered = null;
        int start = page * rows;
        for (int index = start; index < Math.min(matches.size(), start + rows); index++) {
            var entry = matches.get(index);
            int y = rowTop(index - start);
            graphics.renderItem(entry.stack, left + 4, y + 3);
            int countX = left + panelWidth - 62;
            graphics.drawString(font, font.plainSubstrByWidth(entry.name, Math.max(0, countX - left - 28)),
                left + 25, y + 7, 0xFFFFFF);
            if (mouseX >= left + 4 && mouseX < countX && mouseY >= y && mouseY < y + ROW_HEIGHT) {
                hovered = entry;
            }
        }
        if (matches.isEmpty() && visibleGroups.isEmpty())
            graphics.drawCenteredString(font, text("no_results"), width / 2, rowTop(0) + 7, 0xBBBBBB);
        if (pages() > 1) graphics.drawCenteredString(font, (page + 1) + "/" + pages(), left + 43, footer + 6, 0xFFFFFF);
        if (hovered != null) {
            graphics.renderComponentTooltip(font, List.of(hovered.stack.getHoverName(), Component.literal(hovered.id.toString())), mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public void tick() {
        if (pinyinIndex.isEmpty() && index.pinyin.isDone() && !index.pinyin.isCompletedExceptionally()) {
            pinyinIndex = index.pinyin.getNow(List.of());
            if (!pinyinIndex.isEmpty() && !query.isBlank() && !rowFields.contains(getFocused())) rebuildRows();
        }
    }

    private final class BulkScreen extends Screen {
        BulkScreen() {
            super(text("bulk"));
        }

        @Override
        protected void init() {
            int left = width / 2 - 80;
            int top = height / 2;
            var number = addRenderableWidget(new EditBox(font, left, top, 160, 20, title));
            number.setMaxLength(4);
            number.setFilter(value -> value.chars().allMatch(character -> character >= '0' && character <= '9'));
            number.setValue(Integer.toString(draft.stackLimits().bulkLimit()));
            var apply = addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> {
                int limit = Integer.parseInt(number.getValue());
                draft = draft.with(Feature.EXPANDED_STACKS, true).withStackLimits(
                    new ExpandedStacking.Limits(limit, java.util.Map.of()));
                onClose();
            }).bounds(left, top + 27, 77, 20).build());
            number.setResponder(value -> apply.active = !value.isEmpty());
            addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(left + 83, top + 27, 77, 20).build());
            setInitialFocus(number);
        }

        @Override
        public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.render(graphics, mouseX, mouseY, partialTick);
            graphics.drawCenteredString(font, title, width / 2, height / 2 - 39, 0xFFFFFF);
            graphics.drawCenteredString(font, text("bulk_replace"), width / 2, height / 2 - 24, 0xFFFFFF);
            graphics.drawCenteredString(font, text("bulk_range", ExpandedStacking.MAX_COUNT), width / 2, height / 2 - 12, 0xBBBBBB);
        }

        @Override
        public boolean isPauseScreen() {
            return false;
        }

        @Override
        public void onClose() {
            minecraft.setScreen(StackSettingsScreen.this);
        }
    }

    private record Group(Component label, List<Entry> entries) {
    }

    private record Entry(ItemStack stack, ResourceLocation id, String name, String searchName, int original) {
        Entry(ItemStack stack, String name) {
            this(stack, BuiltInRegistries.ITEM.getKey(stack.getItem()), name, name.toLowerCase(Locale.ROOT),
                ExpandedStacking.originalLimit(stack));
        }
    }

    private record ItemIndex(Language language, ClientPacketListener connection, List<Entry> entries, List<Group> mods,
                             CompletableFuture<List<SettingsHomeScreen.SearchText>> pinyin) {
        static ItemIndex create(Language language, ClientPacketListener connection) {
            var entries = visibleItems(connection).stream().map(Item::getDefaultInstance)
                .filter(stack -> ExpandedStacking.supports(stack, ExpandedStacking.originalLimit(stack)))
                .map(stack -> new Entry(stack, stack.getHoverName().getString()))
                .sorted(Comparator.comparing(Entry::searchName).thenComparing(Entry::id))
                .toList();
            var names = entries.stream().map(Entry::searchName).toList();
            // 后台只处理已经取得的名称，不访问物品或语言资源。
            var pinyin = CompletableFuture.supplyAsync(() -> names.stream().map(SettingsHomeScreen.SearchText::of).toList());
            var byMod = new java.util.TreeMap<String, List<Entry>>();
            for (var entry : entries) {
                byMod.computeIfAbsent(entry.id.getNamespace(), key -> new ArrayList<>()).add(entry);
            }
            var mods = byMod.entrySet().stream().map(group -> {
                var id = group.getKey();
                var label = ModList.get().getModContainerById(id)
                    .map(mod -> mod.getModInfo().getDisplayName()).orElse(id);
                return new Group(Component.literal(label), group.getValue());
            }).toList();
            return new ItemIndex(language, connection, entries, mods, pinyin);
        }

        private static java.util.Set<Item> visibleItems(ClientPacketListener connection) {
            if (connection == null) return java.util.Set.of();
            var registries = connection.registryAccess();
            if (CreativeModeTabs.tryRebuildTabContents(connection.enabledFeatures(), false, registries)) {
                for (var tab : CreativeModeTabs.allTabs()) {
                    if (!tab.hasSearchBar()) continue;
                    var items = List.copyOf(tab.getDisplayItems());
                    connection.searchTrees().updateCreativeTooltips(registries, items, CreativeModeTabSearchRegistry.getNameSearchKey(tab));
                    connection.searchTrees().updateCreativeTags(items, CreativeModeTabSearchRegistry.getTagSearchKey(tab));
                }
            }
            var items = new java.util.HashSet<Item>();
            for (var tab : CreativeModeTabs.allTabs()) {
                if (tab.getType() != CreativeModeTab.Type.CATEGORY) continue;
                for (var stack : tab.getSearchTabDisplayItems()) {
                    if (!stack.is(Tags.Items.HIDDEN_FROM_RECIPE_VIEWERS)) items.add(stack.getItem());
                }
            }
            return items;
        }
    }
}
