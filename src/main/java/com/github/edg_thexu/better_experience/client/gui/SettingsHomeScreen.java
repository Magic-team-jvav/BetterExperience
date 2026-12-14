package com.github.edg_thexu.better_experience.client.gui;

import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions.Feature;
import com.github.edg_thexu.better_experience.networks.NetworkHandler;
import com.github.edg_thexu.better_experience.networks.c2s.ServerBoundPacketC2S;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.ModContainer;
import org.jetbrains.annotations.Nullable;
import org.mesdag.portlib.client.gui.PortConfigurationScreen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class SettingsHomeScreen extends Screen {
    private static final int ROWS = 3;
    private final ModContainer container;
    private final @Nullable Screen parent;
    private final List<Button> rows = new ArrayList<>();
    private List<Entry> entries = List.of();
    private List<Entry> matches = List.of();
    private Button previous;
    private Button next;
    private String query = "";
    private int page;
    private int top;

    public SettingsHomeScreen(ModContainer container, @Nullable Screen parent) {
        super(text("title"));
        this.container = container;
        this.parent = parent;
    }

    @Override
    protected void init() {
        int buttonWidth = Math.min(200, width - 20);
        int left = (width - buttonWidth) / 2;
        boolean shimmer = minecraft.level != null && OptionalMod.CONFLUENCE.isLoaded();
        top = Math.max(4, (height - (shimmer ? 182 : 158)) / 2);
        rows.clear();
        entries = featureEntries();
        EditBox search = addRenderableWidget(new EditBox(font, left, top + 16, buttonWidth, 20, text("search")));
        search.setHint(text("search"));
        search.setMaxLength(80);
        search.setValue(query);
        search.setResponder(value -> {
            query = value;
            page = 0;
            updateResults();
        });
        for (int i = 0; i < ROWS; i++) {
            int row = i;
            rows.add(addRenderableWidget(Button.builder(Component.empty(), button -> visibleEntries().get(page * ROWS + row).open().run())
                .bounds(left, top + 40 + i * 24, buttonWidth, 20).build()));
        }
        previous = addRenderableWidget(Button.builder(Component.literal("<"), button -> changePage(-1))
            .bounds(left, top + 110, 22, 18).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), button -> changePage(1))
            .bounds(left + buttonWidth - 22, top + 110, 22, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> onClose())
            .bounds(left, top + (shimmer ? 158 : 134), buttonWidth, 20).build());
        if (shimmer) {
            addRenderableWidget(Button.builder(Component.translatable("better_experience.shimmer.title"), button -> NetworkHandler.CHANNEL.sendToServer(new ServerBoundPacketC2S(6)))
                .bounds(left, top + 134, buttonWidth, 20).build());
        }
        updateResults();
    }

    private List<Entry> categories() {
        boolean inWorld = minecraft.level != null;
        return List.of(
            new Entry(text("world"), text("world_help"), inWorld, () -> minecraft.setScreen(new WorldOptionsScreen(this))),
            new Entry(text("spawning"), text("spawning_help"), inWorld, () -> minecraft.setScreen(new SpawnSettingsScreen(this))),
            new Entry(text("other"), text("other_help"), true, this::openOther));
    }

    private List<Entry> featureEntries() {
        List<Entry> result = new ArrayList<>(categories());
        boolean inWorld = minecraft.level != null;
        boolean confluence = net.minecraftforge.fml.ModList.get().isLoaded("confluence");
        for (Feature feature : Feature.values()) {
            if (feature == Feature.SPAWN_ADJUSTMENTS) continue;
            if (confluence && feature == Feature.WOODEN_ARROW_TABLE) continue;
            String key = "better_experience.world_options." + feature.key();
            result.add(new Entry(Component.translatable(key, "").getString().strip()
                .replaceFirst("[:：]$", "").strip(), Component.translatable(key + "_help"), inWorld,
                () -> minecraft.setScreen(new WorldOptionsScreen(this, feature))));
        }
        for (String key : List.of("rate", "cap", "mobs")) {
            result.add(new Entry(SpawnSettingsScreen.text(key, "1.0").getString().replaceFirst("[:：]\\s*1\\.0×$", ""),
                SpawnSettingsScreen.text(key.equals("mobs") ? "filter_help" : key + "_help"), inWorld, () -> {
                SpawnSettingsScreen spawning = new SpawnSettingsScreen(this);
                minecraft.setScreen(key.equals("mobs") ? new SpawnMobScreen(spawning) : spawning);
            }));
        }
        for (String key : List.of("potion_bag_effect_count", "auto_potion_open", "auto_potion_stack_size", "instantly_drink",
            "ammo_saver_stack_size", "forbidden_magic_boom_staff", "fill_life_on_respawn",
            "rare_drop_pity", "show_outlines", "no_natural_monsters_during_boss")) {
            result.add(configEntry(key));
        }
        if (net.minecraftforge.fml.ModList.get().isLoaded("jei")) result.add(configEntry("quick_jei_fetch"));
        if (confluence) {
            for (String key : List.of("no_consume_summoner", "auto_save_money", "stone_sapling_tree_no_strict",
                "herb_growth_no_strict", "valid_bonemeal_target", "boss_exchange", "boss_bag_shop")) {
                result.add(configEntry(key));
            }
        }
        return result;
    }

    private Entry configEntry(String key) {
        String translation = "better_experience.configuration." + key;
        String help = translation + ".tooltip";
        return new Entry(Component.translatable(translation),
            I18n.exists(help) ? Component.translatable(help) : text("other_help"), true, this::openOther);
    }

    private void openOther() {
        minecraft.setScreen(new PortConfigurationScreen(container, this));
    }

    private List<Entry> visibleEntries() {
        return query.isBlank() ? entries.subList(0, ROWS) : matches;
    }

    private int pages() {
        return Math.max(1, (visibleEntries().size() + ROWS - 1) / ROWS);
    }

    private void changePage(int delta) {
        page = net.minecraft.util.Mth.clamp(page + delta, 0, pages() - 1);
        refreshRows();
    }

    private void updateResults() {
        String needle = query.strip().toLowerCase(Locale.ROOT);
        String pinyin = SearchText.compact(needle);
        matches = needle.isEmpty() ? List.of() : entries.stream().filter(entry -> entry.matches(needle, pinyin)).toList();
        page = net.minecraft.util.Mth.clamp(page, 0, pages() - 1);
        refreshRows();
    }

    private void refreshRows() {
        List<Entry> visible = visibleEntries();
        for (int i = 0; i < ROWS; i++) {
            Button button = rows.get(i);
            int index = page * ROWS + i;
            button.visible = button.active = index < visible.size();
            if (!button.visible) continue;
            Entry entry = visible.get(index);
            button.setMessage(entry.title());
            button.setTooltip(Tooltip.create(entry.help()));
            button.active = entry.enabled();
        }
        previous.visible = next.visible = pages() > 1;
        previous.active = page > 0;
        next.active = page + 1 < pages();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top, 0xffffff);
        if (!query.isBlank() && matches.isEmpty()) {
            graphics.drawCenteredString(font, text("no_results"), width / 2, top + 62, 0xaaaaaa);
        } else if (pages() > 1) {
            graphics.drawCenteredString(font, (page + 1) + "/" + pages(), width / 2, top + 115, 0xffffff);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static Component text(String key) {
        return Component.translatable("better_experience.settings_home." + key);
    }

    private record Entry(Component title, Component help, boolean enabled, Runnable open,
                         SearchText titleSearch, SearchText helpSearch) {
        Entry(Component title, Component help, boolean enabled, Runnable open) {
            this(title, help, enabled, open, SearchText.of(title), SearchText.of(help));
        }

        Entry(String title, Component help, boolean enabled, Runnable open) {
            this(Component.literal(title), help, enabled, open);
        }

        boolean matches(String query, String compactPinyin) {
            return titleSearch.matches(query, compactPinyin) || helpSearch.matches(query, compactPinyin);
        }
    }
}
