package org.confluence.better_experience.intergration.jei;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.handlers.IGhostIngredientHandler;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferContext;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.RecipeTransferResult;
import mezz.jei.api.registration.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.network.PacketDistributor;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.client.gui.container.AutoFishScreen;
import org.confluence.better_experience.client.gui.container.WoodenArrowScreen;
import org.confluence.better_experience.init.ModAttachments;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.module.worldoptions.WoodenArrowRecipe;
import org.confluence.better_experience.networks.c2s.SearchJeiIngredientsPacketC2S;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

@JeiPlugin
public final class BetterExperienceJeiPlugin implements IModPlugin {
    private static final Cache<Integer, IRecipeTransferContext<?, ?>> PENDING_TRANSFERS =
        CacheBuilder.newBuilder().maximumSize(128).expireAfterWrite(1, TimeUnit.MINUTES).build();

    public static void completeNearbyTransfer(int transferId, boolean success) {
        var context = PENDING_TRANSFERS.asMap().remove(transferId);
        if (context != null && context.getPlayer() == Minecraft.getInstance().player) {
            context.completeRecipeTransfer(success ? RecipeTransferResult.SUCCESS : RecipeTransferResult.REJECTED);
        }
    }

    @Override
    public ResourceLocation getPluginUid() {
        return Better_experience.space("nearby_recipe_transfer");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (!OptionalMod.CONFLUENCE.isLoaded()) {
            registration.addRecipeCategories(new WoodenArrowCategory(registration.getJeiHelpers().getGuiHelper()));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var level = Minecraft.getInstance().level;
        if (OptionalMod.CONFLUENCE.isLoaded() || level == null) return;
        var holder = level.getRecipeManager().byKey(WoodenArrowRecipe.ID).orElse(null);
        if (holder != null && holder.value() instanceof WoodenArrowRecipe recipe) {
            registration.addRecipes(WoodenArrowCategory.TYPE, List.of(recipe));
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (!OptionalMod.CONFLUENCE.isLoaded()) {
            registration.addRecipeCatalysts(WoodenArrowCategory.TYPE, Blocks.FLETCHING_TABLE);
        }
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGhostIngredientHandler(AutoFishScreen.class, new FishingFilterGhostHandler());
        registration.addGuiContainerHandler(AutoFishScreen.class, new IGuiContainerHandler<>() {
            @Override
            public List<Rect2i> getGuiExtraAreas(AutoFishScreen screen) {
                return screen.extraAreas();
            }
        });
        if (!OptionalMod.CONFLUENCE.isLoaded()) {
            registration.addRecipeClickArea(WoodenArrowScreen.class, 95, 45, 24, 20, WoodenArrowCategory.TYPE);
        }
    }

    private static final class FishingFilterGhostHandler implements IGhostIngredientHandler<AutoFishScreen> {
        @Override
        public <I> List<Target<I>> getTargetsTyped(AutoFishScreen screen, ITypedIngredient<I> ingredient, boolean doStart) {
            var area = screen.exclusionDropArea();
            var stack = ingredient.getItemStack().orElse(null);
            if (area == null || stack == null || stack.isEmpty()) return List.of();
            return List.of(new Target<>() {
                @Override
                public Rect2i getArea() {
                    return area;
                }

                @Override
                public void accept(I ignored) {
                    screen.excludeDraggedItem(stack);
                }
            });
        }

        @Override
        public void onComplete() {
        }
    }

    @Override
    public void registerRecipeTransferHandlers(IRecipeTransferRegistration registration) {
        var helper = registration.getTransferHelper();
        var info = helper.createBasicRecipeTransferInfo(CraftingMenu.class, MenuType.CRAFTING,
            RecipeTypes.CRAFTING, 1, 9, 10, 36);
        registration.addRecipeTransferHandler(withNearbyTransfer(helper.createUnregisteredRecipeTransferHandler(info)),
            RecipeTypes.CRAFTING);
    }

    public static <C extends AbstractContainerMenu, R> IRecipeTransferHandler<C, R> withNearbyTransfer(IRecipeTransferHandler<C, R> standard) {
        return new NearbyTransferHandler<>(standard);
    }

    private record NearbyTransferHandler<C extends AbstractContainerMenu, R>(IRecipeTransferHandler<C, R> standard)
        implements IRecipeTransferHandler<C, R> {

        @Override
        public Class<? extends C> getContainerClass() {
            return standard.getContainerClass();
        }

        @Override
        public Optional<MenuType<C>> getMenuType() {
            return standard.getMenuType();
        }

        @Override
        public RecipeType<R> getRecipeType() {
            return standard.getRecipeType();
        }

        @Override
        @Deprecated(since = "19.52.0", forRemoval = true)
        @SuppressWarnings("removal") // JEI 19 still requires the legacy overload.
        public @Nullable IRecipeTransferError transferRecipe(C menu, R recipe, IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
            if (!(recipe instanceof RecipeHolder<?> holder) || !canFetch(menu, player, holder)) {
                return standard.transferRecipe(menu, recipe, slots, player, maxTransfer, doTransfer);
            }
            if (!doTransfer) return NearbyTooltip.INSTANCE;
            PacketDistributor.sendToServer(new SearchJeiIngredientsPacketC2S(menu.containerId, holder.id(), 0, maxTransfer));
            return null;
        }

        @Override
        public @Nullable IRecipeTransferError transferRecipe(IRecipeTransferContext<R, C> context, boolean doTransfer) {
            C menu = context.getContainer();
            if (!(context.getRecipe() instanceof RecipeHolder<?> holder) || !canFetch(menu, context.getPlayer(), holder)) {
                return standard.transferRecipe(context, doTransfer);
            }
            if (!doTransfer) return NearbyTooltip.INSTANCE;
            int transferId = context.getTransferId();
            PENDING_TRANSFERS.put(transferId, context);
            PacketDistributor.sendToServer(new SearchJeiIngredientsPacketC2S(menu.containerId, holder.id(), transferId, context.isMaxTransfer()));
            return null;
        }

        private static boolean canFetch(AbstractContainerMenu menu, Player player, RecipeHolder<?> recipe) {
            return player.getData(ModAttachments.TEMP_DATA).nearbyRecipeTransfer()
                && NearbyRecipeTransfer.supports(menu, recipe.value());
        }
    }

    private enum NearbyTooltip implements IRecipeTransferError {
        INSTANCE;

        @Override
        public Type getType() {
            return Type.COSMETIC;
        }

        @Override
        public int getButtonHighlightColor() {
            return 0;
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip) {
            tooltip.add(Component.translatable("jei.tooltip.transfer"));
            tooltip.add(Component.translatable("better_experience.jei.nearby_transfer.tooltip"));
        }
    }
}
