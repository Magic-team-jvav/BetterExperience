package com.github.edg_thexu.better_experience.menu;

import com.github.edg_thexu.better_experience.block.AutoFishBlock;
import com.github.edg_thexu.better_experience.init.ModMenus;
import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.github.edg_thexu.better_experience.module.autofish.FishingCatchFilter;
import com.github.edg_thexu.better_experience.networks.s2c.FishingFilterSnapshotPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.common.item.fishing.IBait;
import org.confluence.terra_curio.common.item.curio.BaseCurioItem;
import org.jetbrains.annotations.NotNull;
import org.mesdag.portlib.network.PortPacketDistributor;

public class AutoFishMenu extends ChestMenu {
    public static final int START = 0;
    public static final int STOP = 1;
    public static final int OPEN_FILTER = 2;
    private static final int ROWS = 6;
    public static final int CATCH_SLOTS = ROWS * 9;
    public static final int ROD_SLOT = CATCH_SLOTS;
    public static final int BAIT_SLOT = ROD_SLOT + 1;
    public static final int ACCESSORY_SLOT = BAIT_SLOT + 1;
    public static final int STORAGE_SLOTS = ACCESSORY_SLOT + 1;
    public static final int EQUIPMENT_MENU_START = CATCH_SLOTS + 36;
    public static final int EQUIPMENT_COUNT = 3;

    public enum Status {
        PENDING("pending"), READY("ready"), DISABLED("disabled"), MISSING_WATER("missing_water"),
        MISSING_ROD("missing_rod"), WAITING("waiting"), RUNNING("running");

        private final String key;

        Status(String key) {
            this.key = key;
        }

        public String translationKey() {
            return "better_experience.autofish." + key;
        }
    }

    private static final Status[] STATUSES = Status.values();
    private final ContainerData access;

    public Status status() {
        int index = access.get(0);
        return index >= 0 && index < STATUSES.length ? STATUSES[index] : Status.PENDING;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!(player instanceof ServerPlayer serverPlayer) || !stillValid(player)
            || !(getContainer() instanceof AutoFishBlock.AutoFishMachineEntity machine)) return false;
        return switch (button) {
            case START -> machine.tryStart(player);
            case STOP -> {
                machine.stop();
                yield true;
            }
            case OPEN_FILTER -> {
                sendFilter(serverPlayer, machine, FishingFilterSnapshotPacket.Result.OPEN);
                yield true;
            }
            default -> false;
        };
    }

    public void applyFilter(ServerPlayer player, int revision, FishingCatchFilter filter) {
        if (!stillValid(player) || !(getContainer() instanceof AutoFishBlock.AutoFishMachineEntity machine)) return;
        boolean saved = machine.updateCatchFilter(revision, filter);
        sendFilter(player, machine, saved ? FishingFilterSnapshotPacket.Result.SAVED : FishingFilterSnapshotPacket.Result.CHANGED);
    }

    private void sendFilter(ServerPlayer player, AutoFishBlock.AutoFishMachineEntity machine,
                            FishingFilterSnapshotPacket.Result result) {
        PortPacketDistributor.sendToPlayer(player, new FishingFilterSnapshotPacket(
            containerId, machine.filterRevision(), machine.catchFilter(), result));
    }

    public AutoFishMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(STORAGE_SLOTS), new SimpleContainerData(1));

    }

    public AutoFishMenu(int containerId, Inventory playerInventory, Container container, ContainerData pAccess) {
        super(ModMenus.AUTO_FISH_MENU.get(), containerId, playerInventory, container, ROWS);
        checkContainerDataCount(pAccess, 1);
        this.access = pAccess;
        for (int index = 0; index < EQUIPMENT_COUNT; index++) {
            int equipment = index;
            addSlot(new Slot(container, ROD_SLOT + index, 8 + index * 18, equipmentEnabled() ? 16 : -16) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    if (!equipmentEnabled()) return false;
                    return switch (equipment) {
                        case 0 -> stack.getItem() instanceof FishingRodItem;
                        case 1 -> stack.getItem() instanceof IBait;
                        case 2 -> OptionalMod.TERRA_CURIO.isLoaded() && stack.getItem() instanceof BaseCurioItem;
                        default -> false;
                    };
                }

                @Override
                public boolean isActive() {
                    return equipmentEnabled() || hasItem();
                }
            });
        }

        addDataSlots(access);
    }

    public boolean showEquipment() {
        return equipmentEnabled() || slots.subList(EQUIPMENT_MENU_START, slots.size()).stream().anyMatch(Slot::hasItem);
    }

    public static boolean equipmentEnabled() {
        return OptionalMod.CONFLUENCE.isLoaded();
    }

    @Override
    protected @NotNull Slot addSlot(Slot slot) {
        int index = slots.size();
        // 装备面板中渔获和背包首行的物品起点分别为 46 和 166。
        int y = slot.y;
        if (equipmentEnabled() && index < EQUIPMENT_MENU_START) {
            y += index < CATCH_SLOTS ? 28 : 27;
        }
        if (index < CATCH_SLOTS) {
            return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), slot.x, y) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
        if (y != slot.y) return super.addSlot(new Slot(slot.container, slot.getContainerSlot(), slot.x, y));
        return super.addSlot(slot);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        if (index < CATCH_SLOTS || index >= EQUIPMENT_MENU_START) {
            if (!moveItemStackTo(stack, CATCH_SLOTS, EQUIPMENT_MENU_START, true)) return ItemStack.EMPTY;
        } else if (!equipmentEnabled() || !moveItemStackTo(stack, EQUIPMENT_MENU_START, slots.size(), false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return before;
    }
}
