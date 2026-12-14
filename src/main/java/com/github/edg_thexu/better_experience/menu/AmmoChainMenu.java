package com.github.edg_thexu.better_experience.menu;

import com.github.edg_thexu.better_experience.data.component.AmmoChainSettings;
import com.github.edg_thexu.better_experience.init.ModDataComponentTypes;
import com.github.edg_thexu.better_experience.init.ModMenus;
import com.github.edg_thexu.better_experience.item.AmmoChain;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class AmmoChainMenu extends AbstractContainerMenu {
    public static final int INVENTORY_GAP = 12;
    private final Inventory inventory;
    private final int sourceSlot;
    private final ItemStack source;

    public AmmoChainMenu(int id, Inventory inventory, int sourceSlot) {
        super(ModMenus.AMMO_CHAIN_MENU.get(), id);
        this.inventory = inventory;
        this.sourceSlot = sourceSlot;
        source = inventory.getItem(sourceSlot);
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addInventorySlot((row + 1) * 9 + column, column, 116 + row * 18);
            }
        }
        for (int column = 0; column < 9; column++) addInventorySlot(column, column, 174);
    }

    private void addInventorySlot(int index, int column, int y) {
        addSlot(new Slot(inventory, index, 8 + column * 18, y + INVENTORY_GAP) {
            @Override
            public boolean mayPickup(Player player) {
                return index != sourceSlot;
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return index != sourceSlot;
            }
        });
    }

    public ItemStack source() {
        return source;
    }

    public AmmoChainSettings settings() {
        return source.getOrDefault(ModDataComponentTypes.AMMO_CHAIN_SETTINGS.get(), AmmoChainSettings.defaults());
    }

    @Override
    public boolean stillValid(Player player) {
        return player == inventory.player && source.getItem() instanceof AmmoChain && inventory.getItem(sourceSlot) == source;
    }

    @Override
    public void clicked(int index, int button, ClickType type, Player player) {
        if (type == ClickType.SWAP && button == sourceSlot) return;
        if (index >= 0 && index < slots.size() && getSlot(index).getContainerSlot() == sourceSlot) return;
        super.clicked(index, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
