package org.confluence.better_experience.menu;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.confluence.better_experience.init.ModMenus;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.module.worldoptions.WoodenArrowRecipe;
import org.confluence.better_experience.module.worldoptions.WorldOptions;
import org.jetbrains.annotations.Nullable;

public final class WoodenArrowMenu extends ItemCombinerMenu {
    private @Nullable WoodenArrowRecipe displayedRecipe;

    public WoodenArrowMenu(int id, Inventory inventory) {
        this(id, inventory, ContainerLevelAccess.NULL);
    }

    public WoodenArrowMenu(int id, Inventory inventory, ContainerLevelAccess access) {
        super(ModMenus.WOODEN_ARROW_MENU.get(), id, inventory, access);
    }

    public static boolean enabled(Level level) {
        return !OptionalMod.CONFLUENCE.isLoaded() && WorldOptions.enabled(level, WorldOptions.Feature.WOODEN_ARROW_TABLE);
    }

    @Override
    protected ItemCombinerMenuSlotDefinition createInputSlotDefinitions() {
        return ItemCombinerMenuSlotDefinition.create()
            .withSlot(0, 27, 47, stack -> stack.is(Items.FEATHER))
            .withSlot(1, 49, 47, stack -> stack.is(Items.STICK))
            .withSlot(2, 71, 47, stack -> stack.is(Items.FLINT))
            .withResultSlot(3, 130, 47)
            .build();
    }

    @Override
    protected boolean isValidBlock(BlockState state) {
        return state.is(Blocks.FLETCHING_TABLE);
    }

    @Override
    public boolean stillValid(Player player) {
        return super.stillValid(player) && (player.level().isClientSide || enabled(player.level()));
    }

    private @Nullable WoodenArrowRecipe matchingRecipe() {
        var level = player.level();
        if (!enabled(level)) return null;
        var holder = level.getRecipeManager().byKey(WoodenArrowRecipe.ID).orElse(null);
        if (holder == null || !(holder.value() instanceof WoodenArrowRecipe recipe)) return null;
        var inputs = new WoodenArrowRecipe.Input(inputSlots.getItem(0), inputSlots.getItem(1), inputSlots.getItem(2));
        return recipe.matches(inputs, level) ? recipe : null;
    }

    @Override
    protected boolean mayPickup(Player player, boolean hasStack) {
        return hasStack && (player.level().isClientSide
            || stillValid(player) && displayedRecipe != null && displayedRecipe.equals(matchingRecipe()));
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        // 结果槽按整组结算，右键拿取和丢弃也必须处理整组箭。
        if (slot == getResultSlot()) {
            if (type == ClickType.PICKUP) button = 0;
            if (type == ClickType.THROW) button = 1;
        }
        super.clicked(slot, button, type, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return slot.index != getResultSlot() && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index == getResultSlot()) {
            ItemStack output = getSlot(index).getItem();
            if (!mayPickup(player, !output.isEmpty())) return ItemStack.EMPTY;
            int room = 0;
            for (int slot = index + 1; slot < slots.size(); slot++) {
                var destination = getSlot(slot);
                ItemStack current = destination.getItem();
                if (current.isEmpty() || ItemStack.isSameItemSameComponents(current, output)) {
                    room += Math.max(0, destination.getMaxStackSize(output) - current.getCount());
                    if (room >= output.getCount()) return super.quickMoveStack(player, index);
                }
            }
            return ItemStack.EMPTY;
        }
        return super.quickMoveStack(player, index);
    }

    @Override
    protected void onTake(Player player, ItemStack stack) {
        if (displayedRecipe == null) return;
        int sticks = displayedRecipe.sticks();
        inputSlots.removeItem(0, 1);
        inputSlots.removeItem(1, sticks);
        inputSlots.removeItem(2, 1);
    }

    @Override
    public void createResult() {
        if (!player.level().isClientSide) {
            displayedRecipe = matchingRecipe();
            resultSlots.setItem(0, displayedRecipe == null ? ItemStack.EMPTY : displayedRecipe.getResultItem(player.registryAccess()));
        }
    }
}
