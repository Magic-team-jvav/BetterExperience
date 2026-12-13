package org.confluence.better_experience.client.gui.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Items;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.gui.container.PotionBagScreen;
import org.confluence.better_experience.init.ModAttachments;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.module.potionbag.PotionEffectRules;
import org.confluence.better_experience.networks.c2s.ServerBoundPacketC2S;
import org.confluence.lib.common.PlayerContainer;
import org.confluence.mod.client.gui.container.ExtraInventoryScreen;
import org.confluence.mod.common.menu.PiggyBankMenu;
import top.theillusivec4.curios.client.gui.CuriosScreen;

import java.util.List;
import java.util.Optional;

@EventBusSubscriber(modid = Better_experience.MODID, value = Dist.CLIENT)
public class PotionScreenManager {

    private static final ResourceLocation EFFECT_BACKGROUND_SMALL_SPRITE = ResourceLocation.withDefaultNamespace("container/inventory/effect_background_small");

    private static final int SIZE = 12;
    private static final int COLUMNS = 15;
    private static final WidgetSprites RECIPE_BUTTON_SPRITES = new WidgetSprites(
        ResourceLocation.withDefaultNamespace("advancements/task_frame_unobtained"),
        ResourceLocation.withDefaultNamespace("advancements/task_frame_obtained")
    );

    private static boolean supports(AbstractContainerScreen<?> screen) {
        return screen instanceof InventoryScreen || screen instanceof PotionBagScreen
            || OptionalMod.CONFLUENCE.isLoaded() && screen instanceof ExtraInventoryScreen;
    }

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !supports(screen)
            || screen instanceof PotionBagScreen) return;
        var button = new ImageButton(20, 20, RECIPE_BUTTON_SPRITES,
            p -> PacketDistributor.sendToServer(new ServerBoundPacketC2S(4)),
            Component.translatable("better_experience.gui.fast_storage")) {
            @Override
            public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
                setPosition(screen.getGuiLeft(), screen.getGuiTop() + 165);
                super.renderWidget(graphics, mouseX, mouseY, partialTick);
                graphics.renderItem(Items.CHEST.getDefaultInstance(), getX() + 2, getY() + 2);
            }
        };
        button.setTooltip(Tooltip.create(button.getMessage()));
        event.addListener(button);
    }

    @SubscribeEvent
    public static void highlight(ContainerScreenEvent.Render.Background event) {
        var screen = event.getContainerScreen();
        if (!supports(screen) && !(screen instanceof CreativeModeInventoryScreen)
            && !(OptionalMod.CURIOS.isLoaded() && screen instanceof CuriosScreen)
            && !(OptionalMod.CONFLUENCE.isLoaded() && (screen.getMenu() instanceof PiggyBankMenu
            || screen.getMenu() instanceof ChestMenu chest && chest.getContainer() instanceof PlayerContainer<?>))
            && !(screen instanceof ContainerScreen && screen.getTitle().equals(Component.translatable("container.enderchest"))))
            return;
        for (var slot : screen.getMenu().slots) {
            if (!slot.isActive() || !slot.hasItem() || PotionEffectRules.effects(slot.getItem()).isEmpty()) continue;
            int x = screen.getGuiLeft() + slot.x;
            int y = screen.getGuiTop() + slot.y;
            event.getGuiGraphics().fillGradient(RenderType.guiOverlay(), x, y, x + 16, y + 16, 0x00200800, 0xf020FFF0, 0);
        }
    }

    private static List<MobEffectInstance> effects(Player player) {
        return player.getData(ModAttachments.AUTO_POTION.get()).getPotions().entrySet().stream()
            .map(entry -> new MobEffectInstance(entry.getKey(), -1, entry.getValue())).sorted().toList();
    }

    private static int hovered(AbstractContainerScreen<?> screen, double x, double y) {
        double dx = x - (screen.getGuiLeft() - 8);
        int dy = screen.getGuiTop() - 1 - (int) Math.floor(y);
        if (dx < 0 || dx >= SIZE * COLUMNS || dy < 0 || dy % (SIZE + 2) >= SIZE) return -1;
        return dy / (SIZE + 2) * COLUMNS + (int) dx / SIZE;
    }

    @SubscribeEvent
    public static void click(ScreenEvent.MouseButtonPressed.Pre event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !supports(screen)) return;
        int index = hovered(screen, event.getMouseX(), event.getMouseY());
        var player = Minecraft.getInstance().player;
        if (index < 0 || player == null) return;
        var effects = effects(player);
        if (index >= effects.size()) return;
        var effect = effects.get(index).getEffect();
        var data = player.getData(ModAttachments.AUTO_POTION.get());
        if (data.isForbidden(effect)) data.removeForbidden(effect);
        else data.addForbidden(effect);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !supports(screen)) return;
        var minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;
        var data = minecraft.player.getData(ModAttachments.AUTO_POTION.get());
        var effects = effects(minecraft.player);
        var graphics = event.getGuiGraphics();
        for (int n = 0; n < effects.size(); n++) {
            int x = screen.getGuiLeft() - 8 + n % COLUMNS * SIZE;
            int y = screen.getGuiTop() - SIZE - n / COLUMNS * (SIZE + 2);
            var effect = effects.get(n).getEffect();
            if (data.isForbidden(effect)) graphics.setColor(0.3F, 0.3F, 0.3F, 1);
            graphics.blitSprite(EFFECT_BACKGROUND_SMALL_SPRITE, x, y, SIZE, SIZE);
            graphics.blit(x + 1, y + 1, 0, 10, 10, minecraft.getMobEffectTextures().get(effect));
            graphics.setColor(1, 1, 1, 1);
        }
        int index = hovered(screen, event.getMouseX(), event.getMouseY());
        if (index >= 0 && index < effects.size()) {
            var effect = effects.get(index);
            graphics.renderTooltip(minecraft.font, List.of(getEffectName(effect),
                    MobEffectUtil.formatDuration(effect, 1, minecraft.player.level().tickRateManager().tickrate())),
                Optional.empty(), event.getMouseX(), event.getMouseY());
        }
    }

    private static Component getEffectName(MobEffectInstance effect) {
        MutableComponent mutablecomponent = effect.getEffect().value().getDisplayName().copy();
        if (effect.getAmplifier() >= 1 && effect.getAmplifier() <= 9) {
            mutablecomponent.append(CommonComponents.SPACE).append(Component.translatable("enchantment.level." + (effect.getAmplifier() + 1)));
        }

        return mutablecomponent;
    }

}
