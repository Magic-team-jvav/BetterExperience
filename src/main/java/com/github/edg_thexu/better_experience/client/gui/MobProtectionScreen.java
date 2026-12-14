package com.github.edg_thexu.better_experience.client.gui;

import com.github.edg_thexu.better_experience.module.worldoptions.MobGriefingProtection.Rule;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Consumer;

final class MobProtectionScreen extends Screen {
    private final Screen parent;
    private final boolean editable;
    private final Consumer<Set<ResourceLocation>> save;
    private final Set<ResourceLocation> blocked;
    private int top;

    MobProtectionScreen(Screen parent, Set<ResourceLocation> blocked, boolean editable, Consumer<Set<ResourceLocation>> save) {
        super(Component.translatable("better_experience.world_options.mob_protection"));
        this.parent = parent;
        this.blocked = new HashSet<>(blocked);
        this.editable = editable;
        this.save = save;
    }

    @Override
    protected void init() {
        int panelWidth = Math.min(230, width - 24);
        int left = (width - panelWidth) / 2;
        top = (height - 124) / 2;
        for (Rule rule : Rule.values()) {
            var button = Button.builder(label(rule), widget -> {
                    if (!blocked.remove(rule.mob)) blocked.add(rule.mob);
                    widget.setMessage(label(rule));
                }).bounds(left, top + rule.ordinal() * 24, panelWidth, 20)
                .tooltip(Tooltip.create(Component.translatable(translationKey(rule) + "_help"))).build();
            addRenderableWidget(button).active = editable;
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> {
            if (editable) save.accept(Set.copyOf(blocked));
            onClose();
        }).bounds(left, top + 102, panelWidth, 20).build());
    }

    private Component label(Rule rule) {
        return Component.translatable(translationKey(rule),
            Component.translatable(blocked.contains(rule.mob) ? "options.on" : "options.off"));
    }

    private static String translationKey(Rule rule) {
        return "better_experience.mob_protection." + rule.key;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, top - 16, 0xFFFFFF);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
