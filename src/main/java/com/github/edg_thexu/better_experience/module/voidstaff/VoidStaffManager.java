package com.github.edg_thexu.better_experience.module.voidstaff;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.item.VoidStaff;
import com.github.edg_thexu.better_experience.networks.s2c.VoidCargoPacket;
import com.github.edg_thexu.better_experience.networks.s2c.VoidStaffRejectedPacket;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.CompoundContainer;
import net.minecraft.world.Container;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.SlotItemHandler;
import org.mesdag.portlib.network.PortPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

// 所有权、保护检查及容器转移均在服务端线程执行。
public final class VoidStaffManager {
    private VoidStaffManager() {
    }

    private static boolean holding(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof VoidStaff && player.mayBuild() && !player.isSpectator();
    }

    public static void synchronize(ServerPlayer player) {
        var cargo = VoidCargoStorage.get(player).cargo(player.getUUID());
        var preview = cargo == null ? Optional.<VoidCargo>empty() : Optional.of(new VoidCargo(cargo.token(),
            cargo.parts().stream().map(part -> new VoidCargo.Part(part.offset(), part.state(), new CompoundTag(), part.display())).toList(), cargo.state()));
        PortPacketDistributor.sendToPlayer(player, new VoidCargoPacket(player.level().dimension().location(), preview));
    }

    public static void pickup(ServerPlayer player, BlockPos origin) {
        if (!holding(player) || !player.isShiftKeyDown() || !VoidPlacementRules.withinReach(player, origin)) return;
        var storage = VoidCargoStorage.get(player);
        if (storage.cargo(player.getUUID()) != null) {
            message(player, "carrying");
            synchronize(player);
            return;
        }
        var level = player.serverLevel();
        if (!level.hasChunkAt(origin)) return;
        var first = level.getBlockState(origin);
        var positions = new ArrayList<BlockPos>();
        positions.add(origin.immutable());
        if (first.getBlock() instanceof ChestBlock && first.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            BlockPos second = origin.relative(ChestBlock.getConnectedDirection(first));
            if (!level.hasChunkAt(second)) {
                message(player, "failed");
                return;
            }
            var other = level.getBlockState(second);
            if (other.getBlock() != first.getBlock() || other.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                || !second.relative(ChestBlock.getConnectedDirection(other)).equals(origin)) {
                message(player, "failed");
                return;
            }
            positions.add(second);
        }
        try {
            var entities = new ArrayList<BlockEntity>();
            var states = new ArrayList<BlockState>();
            var handlers = new ArrayList<IItemHandler>();
            for (var pos : positions) {
                var state = level.getBlockState(pos);
                var entity = level.getBlockEntity(pos);
                boolean container = entity instanceof Container || entity instanceof MenuProvider || entity instanceof EnderChestBlockEntity || entity != null && (
                    entity.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null) != null
                        || entity.getCapability(ForgeCapabilities.FLUID_HANDLER).orElse(null) != null);
                if (!container || !level.mayInteract(player, pos) || state.getDestroySpeed(level, pos) < 0
                    || entity instanceof BaseContainerBlockEntity base && !base.canOpen(player)
                    || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level, pos, state, player))) {
                    message(player, "failed");
                    return;
                }
                entities.add(entity);
                states.add(state);
                var inventory = entity.getCapability(ForgeCapabilities.ITEM_HANDLER).orElse(null);
                if (inventory != null) handlers.add(inventory);
                for (Direction side : Direction.values()) {
                    var sided = entity.getCapability(ForgeCapabilities.ITEM_HANDLER, side).orElse(null);
                    if (sided != null && !handlers.contains(sided)) handlers.add(sided);
                }
            }
            // 序列化之前归还鼠标光标携带的物品，并关闭仍在使用的容器视图。
            for (var viewer : player.server.getPlayerList().getPlayers()) {
                if (viewer.containerMenu != viewer.inventoryMenu && viewer.containerMenu.slots.stream().anyMatch(slot ->
                    entities.stream().anyMatch(entity -> slot.container == entity
                        || entity instanceof Container container && slot.container instanceof CompoundContainer combined && combined.contains(container))
                        || slot instanceof SlotItemHandler itemSlot && handlers.contains(itemSlot.getItemHandler()))) {
                    viewer.closeContainer();
                }
            }
            var parts = new ArrayList<VoidCargo.Part>();
            for (int i = 0; i < positions.size(); i++) {
                var pos = positions.get(i);
                var entity = entities.get(i);
                if (level.getBlockEntity(pos) != entity || level.getBlockState(pos) != states.get(i)) {
                    message(player, "failed");
                    return;
                }
                var data = entity.saveWithFullMetadata();
                // 移除原方块前，确认完整序列化类型可以重建。
                var copy = BlockEntity.loadStatic(pos, states.get(i), data.copy());
                if (copy == null || !copy.getType().isValid(states.get(i))) {
                    message(player, "failed");
                    return;
                }
                var display = entity.getUpdateTag();
                if (display.sizeInBytes() > 16_384) display = new CompoundTag();
                parts.add(new VoidCargo.Part(pos.subtract(origin), states.get(i), data, display));
            }
            var cargo = new VoidCargo(UUID.randomUUID(), parts, first);
            if (player.serverLevel() != level || !holding(player)) {
                message(player, "failed");
                return;
            }
            var replacements = positions.stream().map(pos -> level.getFluidState(pos).createLegacyBlock()).toList();
            var snapshots = transfer(player, positions, replacements, List.of(), true);
            if (snapshots == null) {
                message(player, "failed");
                return;
            }
            storage.put(player.getUUID(), cargo);
            finish(player, snapshots);
            synchronize(player);
            message(player, "picked_up");
        } catch (RuntimeException exception) {
            Better_experience.LOGGER.error("Cannot lift container at {}", origin, exception);
            message(player, "failed");
        }
    }

    public static void changeState(ServerPlayer player, int slot, UUID token, BlockState state) {
        var cargo = owned(player, slot, token);
        if (cargo == null || !VoidPlacementRules.validState(cargo.parts().get(0).state(), state)) return;
        VoidCargoStorage.get(player).put(player.getUUID(), cargo.withState(state));
        synchronize(player);
    }

    private static VoidCargo owned(ServerPlayer player, int slot, UUID token) {
        if (!holding(player) || player.getInventory().selected != slot) return null;
        var cargo = VoidCargoStorage.get(player).cargo(player.getUUID());
        return cargo != null && cargo.token().equals(token) ? cargo : null;
    }

    public static void place(ServerPlayer player, int slot, UUID token, BlockPos origin, BlockState state) {
        var cargo = owned(player, slot, token);
        if (cargo == null || !player.isShiftKeyDown() || !VoidPlacementRules.withinReach(player, origin)
            || !VoidPlacementRules.validState(cargo.parts().get(0).state(), state)) return;
        var level = player.serverLevel();
        try {
            var positions = new ArrayList<BlockPos>();
            var states = new ArrayList<BlockState>();
            var entities = new ArrayList<BlockEntity>();
            var primary = cargo.parts().get(0).state();
            var rotation = VoidPlacementRules.rotation(primary, state);
            for (var part : cargo.parts()) {
                var pos = origin.offset(part.offset().rotate(rotation));
                var desired = part.offset().equals(BlockPos.ZERO) ? state : VoidPlacementRules.partState(part, primary, state);
                if (!VoidPlacementRules.canPlace(level, pos, desired) || !level.mayInteract(player, pos)) {
                    reject(player, cargo, origin);
                    return;
                }
                var data = part.data();
                data.putInt("x", pos.getX());
                data.putInt("y", pos.getY());
                data.putInt("z", pos.getZ());
                var entity = BlockEntity.loadStatic(pos, desired, data);
                if (entity == null || !entity.getType().isValid(desired)) {
                    message(player, "failed");
                    return;
                }
                positions.add(pos);
                states.add(desired);
                entities.add(entity);
            }
            if (player.serverLevel() != level) return;
            var snapshots = transfer(player, positions, states, entities, false);
            if (snapshots == null) {
                reject(player, cargo, origin);
                return;
            }
            VoidCargoStorage.get(player).remove(player.getUUID());
            finish(player, snapshots);
            synchronize(player);
            message(player, "placed");
        } catch (RuntimeException exception) {
            Better_experience.LOGGER.error("Cannot place carried container at {}", origin, exception);
            message(player, "failed");
        }
    }

    // 完整转移通过后再发出通知并处理掉落。
    private static List<BlockSnapshot> transfer(ServerPlayer player, List<BlockPos> positions, List<BlockState> states,
                                                List<BlockEntity> entities, boolean lifting) {
        var level = player.serverLevel();
        if (level.captureBlockSnapshots || level.restoringBlockSnapshots) return null;
        var originals = positions.stream().map(pos -> BlockSnapshot.create(level.dimension(), level, pos, Block.UPDATE_ALL)).toList();
        var captured = new ArrayList<BlockSnapshot>();
        int firstSnapshot = level.capturedBlockSnapshots.size();
        boolean accepted = false;
        try {
            level.captureBlockSnapshots = true;
            level.restoringBlockSnapshots = true;
            if (lifting) positions.forEach(level::removeBlockEntity);
            for (int i = 0; i < positions.size(); i++) {
                if (!level.setBlock(positions.get(i), states.get(i), Block.UPDATE_ALL)) return null;
            }
            level.restoringBlockSnapshots = false;
            if (!lifting) {
                boolean canceled = originals.size() > 1 ? ForgeEventFactory.onMultiBlockPlace(player, originals, Direction.UP)
                    : ForgeEventFactory.onBlockPlace(player, originals.get(0), Direction.UP);
                if (canceled) return null;
            }
            if (!holding(player) || player.serverLevel() != level
                || !lifting && !VoidPlacementRules.withinReach(player, positions.get(0))) return null;
            for (int i = 0; i < positions.size(); i++) {
                if (level.getBlockState(positions.get(i)) != states.get(i) || !level.mayInteract(player, positions.get(i)))
                    return null;
            }
            if (level.capturedBlockSnapshots.subList(firstSnapshot, level.capturedBlockSnapshots.size()).stream()
                .anyMatch(snapshot -> !positions.contains(snapshot.getPos()))) return null;
            if (!lifting) for (int i = 0; i < entities.size(); i++) {
                level.removeBlockEntity(positions.get(i));
                level.setBlockEntity(entities.get(i));
                if (level.getBlockEntity(positions.get(i)) != entities.get(i)) return null;
                entities.get(i).setChanged();
            }
            accepted = true;
            return originals;
        } finally {
            level.captureBlockSnapshots = false;
            var pending = level.capturedBlockSnapshots.subList(firstSnapshot, level.capturedBlockSnapshots.size());
            captured.addAll(pending);
            pending.clear();
            level.restoringBlockSnapshots = true;
            try {
                if (!accepted) {
                    for (var snapshot : com.google.common.collect.Lists.reverse(captured))
                        snapshot.restore(true, false);
                    for (var snapshot : com.google.common.collect.Lists.reverse(originals))
                        snapshot.restore(true, false);
                }
            } finally {
                level.restoringBlockSnapshots = false;
            }
        }
    }

    private static void finish(ServerPlayer player, List<BlockSnapshot> snapshots) {
        var level = player.serverLevel();
        // 缓存所有权已经移交，后续通知失败时仍保留已提交的转移。
        for (var snapshot : snapshots)
            try {
                var pos = snapshot.getPos();
                var state = level.getBlockState(pos);
                state.onPlace(level, pos, snapshot.getReplacedBlock(), false);
                level.markAndNotifyBlock(pos, level.getChunkAt(pos), snapshot.getReplacedBlock(), state, Block.UPDATE_ALL, 512);
            } catch (RuntimeException exception) {
                Better_experience.LOGGER.error("Container transferred, but neighbor notification failed at {}", snapshot.getPos(), exception);
            }
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("better_experience.void_staff." + key), true);
    }

    private static void reject(ServerPlayer player, VoidCargo cargo, BlockPos pos) {
        PortPacketDistributor.sendToPlayer(player, new VoidStaffRejectedPacket(cargo.token(), pos));
        message(player, "blocked");
    }
}
