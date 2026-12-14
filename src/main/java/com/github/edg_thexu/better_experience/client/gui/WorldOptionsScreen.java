package com.github.edg_thexu.better_experience.client.gui;

import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions;
import com.github.edg_thexu.better_experience.module.worldoptions.WorldOptions.Feature;
import com.github.edg_thexu.better_experience.networks.NetworkHandler;
import com.github.edg_thexu.better_experience.networks.c2s.WorldOptionsPacket;
import com.github.edg_thexu.better_experience.networks.s2c.WorldOptionsSnapshotPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public final class WorldOptionsScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final Feature[] FEATURES = Arrays.stream(Feature.values())
        .filter(feature -> feature != Feature.SPAWN_ADJUSTMENTS).toArray(Feature[]::new);
    private int perPage = 2;
    private int pageNavY;
    private @Nullable Feature initialFeature;
    private final @Nullable Screen parent;
    private static final AtomicInteger NEXT = new AtomicInteger();
    private final int request = NEXT.incrementAndGet();
    private final Map<Feature, Button> toggles = new EnumMap<>(Feature.class);
    private @Nullable WorldOptionsSnapshotPacket snapshot;
    private WorldOptions.Values draft = WorldOptions.Values.DEFAULT;
    private Button apply;
    private Button reset;
    private boolean dirty;
    private int changedDelegated;
    private int top;
    private int ticks;
    private int page;
    private Button previous;
    private Button next;

    public WorldOptionsScreen(@Nullable Screen parent) {
        super(text("title"));
        this.parent = parent;
    }

    WorldOptionsScreen(@Nullable Screen parent, Feature feature) {
        this(parent);
        initialFeature = feature;
    }

    private static Component text(String key, Object... arguments) {
        return Component.translatable("better_experience.world_options." + key, arguments);
    }

    public static void receive(WorldOptionsSnapshotPacket packet) {
        if (Minecraft.getInstance().screen instanceof WorldOptionsScreen screen && packet.request() == screen.request) {
            screen.accept(packet);
        }
    }

    private void accept(WorldOptionsSnapshotPacket packet) {
        if (!packet.values().valid()) return;
        snapshot = packet;
        if (!dirty) {
            draft = packet.values();
        } else {
            draft = draft.with(Feature.SPAWN_ADJUSTMENTS, packet.values().enabled(Feature.SPAWN_ADJUSTMENTS));
            for (Feature feature : Feature.values()) {
                if (feature.delegated() && (changedDelegated & feature.bit()) == 0) {
                    draft = draft.with(feature, packet.values().enabled(feature));
                }
            }
        }
        refresh();
    }

    @Override
    protected void init() {
        if (minecraft.level == null) {
            snapshot = null;
            draft = WorldOptions.Values.DEFAULT;
            dirty = false;
        }
        int panelWidth = Math.min(340, width - 24);
        int left = (width - panelWidth) / 2;
        int half = (panelWidth - 4) / 2;
        int firstItem = initialFeature == null ? page * perPage : Arrays.asList(FEATURES).indexOf(initialFeature);
        initialFeature = null;
        int rows = Mth.clamp((height - 114) / ROW_HEIGHT, 1, (FEATURES.length + 1) / 2);
        perPage = rows * 2;
        page = Math.min(firstItem / perPage, pages() - 1);
        int contentHeight = rows * ROW_HEIGHT + 72 + (pages() > 1 ? 22 : 0);
        top = Math.max(24, (height - contentHeight) / 2);
        pageNavY = top + 24 + rows * ROW_HEIGHT;
        int footer = pageNavY + (pages() > 1 ? 22 : 0);
        rebuildToggles(left, half);
        previous = addRenderableWidget(Button.builder(Component.literal("<"), ignored -> changePage(-1))
            .bounds(left, pageNavY, 22, 16).build());
        next = addRenderableWidget(Button.builder(Component.literal(">"), ignored -> changePage(1))
            .bounds(left + panelWidth - 22, pageNavY, 22, 16).build());
        apply = addRenderableWidget(Button.builder(text("apply"), ignored -> send(true))
            .bounds(left, footer, half, 20).build());
        reset = addRenderableWidget(Button.builder(text("defaults"), ignored -> {
            draft = resetValues();
            changedDelegated = 0;
            changed();
        }).bounds(left + half + 4, footer, half, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), ignored -> onClose())
            .bounds(left, footer + 24, panelWidth, 20).build());
        refresh();
        send(false);
    }

    private int pages() {
        return (FEATURES.length + perPage - 1) / perPage;
    }

    private void changePage(int delta) {
        page = Mth.clamp(page + delta, 0, pages() - 1);
        int panelWidth = Math.min(340, width - 24);
        rebuildToggles((width - panelWidth) / 2, (panelWidth - 4) / 2);
        refresh();
    }

    private void rebuildToggles(int left, int half) {
        toggles.values().forEach(this::removeWidget);
        toggles.clear();
        for (int index = 0; index < perPage && page * perPage + index < FEATURES.length; index++) {
            Feature feature = FEATURES[page * perPage + index];
            Button button = addRenderableWidget(Button.builder(Component.empty(), ignored -> {
                    if (feature == Feature.MOB_PROTECTION) {
                        minecraft.setScreen(new MobProtectionScreen(this, draft.protectedMobs(), editable(), mobs -> {
                            draft = draft.withProtectedMobs(mobs);
                            changed();
                        }));
                        return;
                    }
                    if (feature == Feature.EXPANDED_STACKS) {
                        minecraft.setScreen(new StackSettingsScreen(this, draft, editable(), updated -> {
                            draft = draft.with(feature, updated.enabled(feature)).withStackLimits(updated.stackLimits());
                            changed();
                        }));
                        return;
                    }
                    draft = draft.with(feature, !draft.enabled(feature));
                    if (feature.delegated() && snapshot != null) {
                        if (draft.enabled(feature) == snapshot.values().enabled(feature))
                            changedDelegated &= ~feature.bit();
                        else changedDelegated |= feature.bit();
                    }
                    changed();
                }).bounds(left + index % 2 * (half + 4), top + 24 + index / 2 * ROW_HEIGHT, half, 20)
                .tooltip(Tooltip.create(text(feature.key() + "_help"))).build());
            toggles.put(feature, button);
        }
    }

    private boolean editable() {
        return minecraft.level != null && snapshot != null && snapshot.editable();
    }

    private WorldOptions.Values resetValues() {
        WorldOptions.Values defaults = WorldOptions.Values.DEFAULT;
        if (snapshot != null) {
            for (Feature feature : Feature.values()) {
                if (feature.delegated()) defaults = defaults.with(feature, snapshot.values().enabled(feature));
            }
        }
        return defaults.with(Feature.SPAWN_ADJUSTMENTS, draft.enabled(Feature.SPAWN_ADJUSTMENTS));
    }

    private void changed() {
        dirty = snapshot == null || !draft.equals(snapshot.values());
        refresh();
    }

    private void refresh() {
        boolean editable = editable();
        toggles.forEach((feature, button) -> {
            button.setMessage(feature == Feature.MOB_PROTECTION ? text("mob_protection")
                : text(feature.key(), Component.translatable(draft.enabled(feature) ? "options.on" : "options.off")));
            button.active = editable || ((feature == Feature.MOB_PROTECTION || feature == Feature.EXPANDED_STACKS) && snapshot != null);
        });
        reset.active = editable && !draft.equals(resetValues());
        apply.active = editable && dirty;
        previous.visible = next.visible = pages() > 1;
        previous.active = page > 0;
        next.active = page + 1 < pages();
    }

    private void send(boolean update) {
        if (minecraft.level == null || update && !editable()) return;
        NetworkHandler.CHANNEL.sendToServer(new WorldOptionsPacket(request, update, changedDelegated, draft));
        if (update) {
            changedDelegated = 0;
            dirty = false;
            apply.active = false;
        }
    }

    @Override
    public void tick() {
        if (minecraft.level == null) {
            snapshot = null;
            dirty = false;
            refresh();
        } else if (++ticks % 40 == 0) {
            send(false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top - 18, 0xFFFFFF);
        Component status = minecraft.level == null ? text("join_world")
            : snapshot == null ? Component.translatable("multiplayer.status.pinging")
            : text(snapshot.editable() ? "world_scope" : "read_only");
        graphics.drawCenteredString(font, status, width / 2, top + 5, 0xA9BCCB);
        if (pages() > 1)
            graphics.drawCenteredString(font, (page + 1) + "/" + pages(), width / 2, pageNavY + 4, 0xCBD8DF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (dirty) send(true);
        minecraft.setScreen(parent);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (pages() > 1 && scrollY != 0) {
            changePage(scrollY > 0 ? -1 : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }
}
