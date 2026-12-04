package org.confluence.better_experience.intergration.jei;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.confluence.better_experience.config.CommonConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class NearbyRecipeTransfer {
    private static final int RANGE = 5;
    private static final int GRID_SIZE = 9;
    private static final int INVENTORY_SIZE = 36;

    private NearbyRecipeTransfer() {
    }

    public static boolean supports(CraftingRecipe recipe) {
        return !recipe.isSpecial() && (recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe);
    }

    public static void fill(ServerPlayer player, int menuId, ResourceLocation recipeId) {
        if (!CommonConfig.QUICK_JEI_FETCH.get() || player.isSpectator()
            || !(player.containerMenu instanceof CraftingMenu menu) || menu.containerId != menuId
            || !menu.stillValid(player) || !menu.getCarried().isEmpty()) return;

        ServerLevel level = player.serverLevel();
        var found = level.getRecipeManager().byKey(recipeId).orElse(null);
        if (found == null || found.value().getType() != RecipeType.CRAFTING
            || !(found.value() instanceof CraftingRecipe recipe) || !supports(recipe)
            || !recipe.canCraftInDimensions(3, 3) || recipe.isIncomplete()
            || (level.getGameRules().getBoolean(GameRules.RULE_LIMITED_CRAFTING)
            && !player.getRecipeBook().contains(recipeId))) return;

        if (!transfer(player, menu, new RecipeHolder<>(recipeId, recipe))) {
            player.sendSystemMessage(Component.translatable("better_experience.jei.nearby_transfer.failed"));
        }
    }

    private static boolean transfer(ServerPlayer player, CraftingMenu menu, RecipeHolder<CraftingRecipe> recipe) {
        List<Ingredient> layout = new ArrayList<>(Collections.nCopies(GRID_SIZE, Ingredient.EMPTY));
        var ingredients = recipe.value().getIngredients();
        if (ingredients.isEmpty() || ingredients.size() > GRID_SIZE) return false;
        int width = recipe.value() instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        if (width < 1 || width > 3) return false;
        for (int i = 0; i < ingredients.size(); i++) {
            int slot = i / width * 3 + i % width;
            if (slot >= GRID_SIZE) return false;
            layout.set(slot, ingredients.get(i));
        }

        Inventory inventory = player.getInventory();
        List<ItemStack> backpack = new ArrayList<>(INVENTORY_SIZE);
        List<ItemStack> previousGrid = new ArrayList<>(GRID_SIZE);
        List<Source> sources = new ArrayList<>();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack stack = inventory.getItem(i).copy();
            backpack.add(stack);
            sources.add(new Source(inventory, i, stack));
        }
        for (int i = 0; i < GRID_SIZE; i++) {
            var slot = menu.getSlot(i + 1);
            ItemStack stack = slot.getItem().copy();
            previousGrid.add(stack);
            sources.add(new Source(slot.container, slot.getContainerSlot(), stack));
        }
        int localSources = sources.size();

        List<Unit> units = matchingUnits(sources, layout);
        if (!assignMissing(layout, units)) {
            collectNearby(player, sources, layout);
            units.addAll(matchingUnits(sources.subList(localSources, sources.size()), layout));
            if (!assignMissing(layout, units)) return false;
        }

        List<ItemStack> result = new ArrayList<>(Collections.nCopies(GRID_SIZE, ItemStack.EMPTY));
        for (Unit unit : units) {
            if (unit.gridSlot < 0) continue;
            ItemStack stack = unit.source.remaining();
            result.set(unit.gridSlot, stack.copyWithCount(1));
            stack.shrink(1);
        }
        CraftingInput input = CraftingInput.of(3, 3, result);
        if (!recipe.value().matches(input, player.level())) return false;
        ItemStack output = recipe.value().assemble(input, player.level().registryAccess());
        if (output.isEmpty() || !output.isItemEnabled(player.level().enabledFeatures())) return false;
        for (ItemStack remainder : previousGrid) {
            if (!store(backpack, remainder, inventory.getMaxStackSize())) return false;
        }

        // 容器权限事件可能改变现有物品。提交前重新核对菜单和参与的槽位。
        if (player.containerMenu != menu || !menu.stillValid(player) || !menu.getCarried().isEmpty()
            || sources.stream().anyMatch(source -> !source.isCurrent(player.serverLevel()))) {
            return false;
        }

        // 先在副本上配齐整组材料并安置旧合成格，再一次性更新容器。
        menu.beginPlacingRecipe();
        try {
            for (int i = localSources; i < sources.size(); i++) {
                Source source = sources.get(i);
                if (source.remaining().getCount() == source.original().getCount()) continue;
                source.container().setItem(source.slot(), source.remaining());
                source.container().setChanged();
            }
            for (int i = 0; i < backpack.size(); i++) inventory.setItem(i, backpack.get(i));
            inventory.setChanged();
            for (int i = 0; i < GRID_SIZE; i++) menu.getSlot(i + 1).set(result.get(i));
        } finally {
            menu.finishPlacingRecipe(recipe);
        }
        menu.broadcastChanges();
        return true;
    }

    private static List<Unit> matchingUnits(List<Source> sources, List<Ingredient> layout) {
        List<Unit> units = new ArrayList<>();
        for (Source source : sources) {
            ItemStack stack = source.remaining();
            if (stack.isEmpty() || layout.stream().noneMatch(ingredient -> !ingredient.isEmpty() && ingredient.test(stack)))
                continue;
            for (int i = 0; i < Math.min(stack.getCount(), GRID_SIZE); i++) units.add(new Unit(source));
        }
        return units;
    }

    private static boolean assignMissing(List<Ingredient> layout, List<Unit> units) {
        boolean[] assigned = new boolean[GRID_SIZE];
        for (Unit unit : units) {
            if (unit.gridSlot >= 0) assigned[unit.gridSlot] = true;
        }
        boolean complete = true;
        for (int i = 0; i < layout.size(); i++) {
            if (!layout.get(i).isEmpty() && !assigned[i] && !assign(i, layout, units, new boolean[GRID_SIZE])) {
                complete = false;
            }
        }
        return complete;
    }

    private static boolean assign(int slot, List<Ingredient> layout, List<Unit> units, boolean[] visited) {
        if (visited[slot]) return false;
        visited[slot] = true;
        Ingredient ingredient = layout.get(slot);
        for (Unit unit : units) {
            if (!ingredient.test(unit.source.remaining())) continue;
            // 标签材料有多种选择时，可以挪开已有分配，为限制更严格的槽位腾出材料。
            if (unit.gridSlot < 0 || assign(unit.gridSlot, layout, units, visited)) {
                unit.gridSlot = slot;
                return true;
            }
        }
        return false;
    }

    private static boolean store(List<ItemStack> backpack, ItemStack remainder, int inventoryLimit) {
        if (remainder.isEmpty()) return true;
        for (ItemStack stack : backpack) {
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, remainder)) {
                int room = Math.min(inventoryLimit, stack.getMaxStackSize()) - stack.getCount();
                int moved = Math.min(Math.max(room, 0), remainder.getCount());
                stack.grow(moved);
                remainder.shrink(moved);
                if (remainder.isEmpty()) return true;
            }
        }
        for (int i = 0; i < backpack.size(); i++) {
            if (!backpack.get(i).isEmpty()) continue;
            int moved = Math.min(remainder.getCount(), Math.min(inventoryLimit, remainder.getMaxStackSize()));
            backpack.set(i, remainder.copyWithCount(moved));
            remainder.shrink(moved);
            if (remainder.isEmpty()) return true;
        }
        return false;
    }

    private static void collectNearby(ServerPlayer player, List<Source> sources, List<Ingredient> layout) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RANGE, -RANGE, -RANGE), center.offset(RANGE, RANGE, RANGE))) {
            if (!level.hasChunkAt(pos)) continue;
            var blockEntity = level.getBlockEntity(pos);
            if (!(blockEntity instanceof RandomizableContainerBlockEntity container) || container.getLootTable() != null)
                continue;
            var state = level.getBlockState(pos);
            if (state.is(Blocks.CHEST) || state.is(Blocks.TRAPPED_CHEST)) {
                if (!(container instanceof ChestBlockEntity)
                    || ChestBlock.getContainer((ChestBlock) state.getBlock(), state, level, pos, false) == null)
                    continue;
                if (state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                    BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
                    if (!level.hasChunkAt(other) || !(level.getBlockEntity(other) instanceof ChestBlockEntity otherChest)
                        || otherChest.getLootTable() != null || !canAccess(player, other, otherChest)) continue;
                }
            } else if (!state.is(Blocks.BARREL) || !(container instanceof BarrelBlockEntity)) {
                continue;
            }
            if (!canAccess(player, pos, container)) continue;
            for (int i = 0; i < container.getContainerSize(); i++) {
                ItemStack stack = container.getItem(i);
                if (!stack.isEmpty() && layout.stream().anyMatch(ingredient -> !ingredient.isEmpty() && ingredient.test(stack))) {
                    sources.add(new Source(container, i, stack.copy()));
                }
            }
        }
    }

    private static boolean canAccess(ServerPlayer player, BlockPos pos, RandomizableContainerBlockEntity container) {
        ServerLevel level = player.serverLevel();
        if (!level.getWorldBorder().isWithinBounds(pos) || !level.mayInteract(player, pos)
            || !container.stillValid(player) || !container.canOpen(player)) return false;
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        var event = NeoForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickBlock(player, InteractionHand.MAIN_HAND, pos, hit));
        return !event.isCanceled() && event.getUseBlock() != TriState.FALSE;
    }

    private record Source(Container container, int slot, ItemStack original, ItemStack remaining) {
        private Source(Container container, int slot, ItemStack remaining) {
            this(container, slot, remaining.copy(), remaining);
        }

        private boolean isCurrent(ServerLevel level) {
            if (container instanceof RandomizableContainerBlockEntity block
                && (block.isRemoved() || !level.hasChunkAt(block.getBlockPos())
                || level.getBlockEntity(block.getBlockPos()) != block || block.getLootTable() != null)) {
                return false;
            }
            return ItemStack.matches(original, container.getItem(slot));
        }
    }

    private static final class Unit {
        private final Source source;
        private int gridSlot = -1;

        private Unit(Source source) {
            this.source = source;
        }
    }
}
