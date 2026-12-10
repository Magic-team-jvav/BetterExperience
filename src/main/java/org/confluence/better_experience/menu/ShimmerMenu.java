package org.confluence.better_experience.menu;

import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.init.ModMenus;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.intergration.confluence.ShimmerConversion;
import org.confluence.better_experience.item.ShimmerShip;

import java.util.ArrayDeque;

public final class ShimmerMenu extends AbstractContainerMenu {
    public static final int CONVERT_ALL = 0;
    public static final int CONVERT_ONE = 1;
    public static final int PREVIEW_ALL = 2;
    public static final int PREVIEW_ONE = 3;

    private final SimpleContainer input = new ConversionContainer(1);
    public static final int OUTPUTS = 54;
    private final SimpleContainer output = new ConversionContainer(OUTPUTS);
    private final DataSlot preview = DataSlot.standalone();
    private final Player owner;
    private ItemStack inspected = ItemStack.EMPTY;
    private ShimmerConversion.Plan recipe;
    private final ArrayDeque<ItemStack> pending = new ArrayDeque<>();

    public ShimmerMenu(int id, Inventory inventory) {
        super(ModMenus.SHIMMER.get(), id);
        owner = inventory.player;
        addDataSlot(preview);
        addSlot(new Slot(input, 0, 98, 132));
        for (int i = 0; i < OUTPUTS; i++) {
            addSlot(new Slot(output, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }

                @Override
                public boolean mayPickup(Player player) {
                    return !isPreview();
                }

                @Override
                public void onTake(Player player, ItemStack stack) {
                    super.onTake(player, stack);
                    if (!player.level().isClientSide && !hasItem() && !pending.isEmpty()) set(pending.removeFirst());
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, 9 + column + row * 9, 8 + column * 18, 156 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 214));
    }

    @Override
    public boolean stillValid(Player player) {
        return OptionalMod.CONFLUENCE.isLoaded() && (player.level().isClientSide || ShimmerShip.unlocked(player));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (player.level().isClientSide || !stillValid(player)) return false;
        if (!isPreview() || recipe == null || !ItemStack.matches(inspected, input.getItem(0))) return false;
        if (button == PREVIEW_ALL || button == PREVIEW_ONE) {
            showPreview(button == PREVIEW_ONE);
            broadcastChanges();
            return true;
        }
        if (button != CONVERT_ALL && button != CONVERT_ONE) return false;

        var result = button == CONVERT_ONE ? recipe.single() : recipe.all();
        input.removeItem(0, result.cost());
        fillOutput(result);
        result.outputs().stream().skip(OUTPUTS).map(ItemStack::copy).forEach(pending::addLast);
        recipe = null;
        preview.set(0);
        inspected = ItemStack.EMPTY;
        broadcastChanges();
        return true;
    }

    public boolean isPreview() {
        return preview.get() != 0;
    }

    public boolean isSinglePreview() {
        return preview.get() == 2;
    }

    private void showPreview(boolean single) {
        preview.set(single ? 2 : 1);
        fillOutput(single ? recipe.single() : recipe.all());
    }

    private void fillOutput(ShimmerConversion.Result result) {
        output.clearContent();
        for (int i = 0; i < Math.min(OUTPUTS, result.outputs().size()); i++) {
            output.setItem(i, result.outputs().get(i).copy());
        }
    }

    @Override
    public void broadcastChanges() {
        ItemStack stack = input.getItem(0);
        if (!owner.level().isClientSide && (isPreview() || output.isEmpty()) && !ItemStack.matches(inspected, stack)) {
            inspected = stack.copy();
            boolean single = isSinglePreview();
            recipe = stack.isEmpty() ? null : ShimmerConversion.find(owner, stack);
            if (recipe == null) {
                preview.set(0);
                output.clearContent();
            } else {
                showPreview(single);
            }
        }
        super.broadcastChanges();
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (isPreview() && slot > 0 && slot <= OUTPUTS) return;
        super.clicked(slot, button, type, player);
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return !(isPreview() && slot.container == output) && super.canTakeItemForPickAll(stack, slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        ItemStack stack = slot.getItem();
        if (stack.isEmpty() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack original = stack.copy();
        if (!(index <= OUTPUTS ? moveItemStackTo(stack, OUTPUTS + 1, slots.size(), true) : moveItemStackTo(stack, 0, 1, false)))
            return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (player.level().isClientSide) return;
        clearContainer(player, input);
        if (!isPreview()) clearContainer(player, output);
        while (!pending.isEmpty()) {
            output.setItem(0, pending.removeFirst());
            clearContainer(player, output);
        }
    }

    private static final class ConversionContainer extends SimpleContainer {
        private ConversionContainer(int size) {
            super(size);
        }

        @Override
        public int getMaxStackSize(ItemStack stack) {
            return stack.getMaxStackSize();
        }
    }

}
