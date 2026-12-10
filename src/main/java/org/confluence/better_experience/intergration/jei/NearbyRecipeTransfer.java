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
import net.minecraft.world.inventory.AbstractContainerMenu;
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
import org.confluence.better_experience.intergration.OptionalMod;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;

public final class NearbyRecipeTransfer {
    private static final int RANGE = 5;
    private static final int INVENTORY_SIZE = 36;

    private NearbyRecipeTransfer() {
    }

    static boolean supportsVanilla(CraftingRecipe recipe) {
        return !recipe.isSpecial() && (recipe instanceof ShapedRecipe || recipe instanceof ShapelessRecipe);
    }

    public static boolean supports(AbstractContainerMenu menu, Recipe<?> recipe) {
        if (menu instanceof CraftingMenu) {
            return recipe instanceof CraftingRecipe crafting && supportsVanilla(crafting)
                && recipe.getType() == RecipeType.CRAFTING;
        }
        return OptionalMod.CONFLUENCE.isLoaded() && ConfluenceCraftingTransfer.supports(menu, recipe);
    }

    public static boolean fill(ServerPlayer player, int menuId, ResourceLocation recipeId, boolean maxTransfer) {
        AbstractContainerMenu menu = player.containerMenu;
        if (!CommonConfig.QUICK_JEI_FETCH.get() || player.isSpectator()
            || menu.containerId != menuId
            || !menu.stillValid(player) || !menu.getCarried().isEmpty()) return false;

        ServerLevel level = player.serverLevel();
        var found = level.getRecipeManager().byKey(recipeId).orElse(null);
        if (found == null || !supports(menu, found.value()) || found.value().isIncomplete()
            || (found.value() instanceof CraftingRecipe && level.getGameRules().getBoolean(GameRules.RULE_LIMITED_CRAFTING)
            && !player.getRecipeBook().contains(recipeId))) return false;

        Target target = menu instanceof CraftingMenu crafting
            ? vanillaTarget(player, crafting, new RecipeHolder<>(recipeId, (CraftingRecipe) found.value()))
            : ConfluenceCraftingTransfer.target(player, menu, found.value());
        boolean success = target != null && transfer(player, menu, target, maxTransfer);
        if (!success) {
            player.sendSystemMessage(Component.translatable("better_experience.jei.nearby_transfer.failed"));
        }
        return success;
    }

    private static @Nullable Target vanillaTarget(ServerPlayer player, CraftingMenu menu, RecipeHolder<CraftingRecipe> holder) {
        var recipe = holder.value();
        var requirements = layout(recipe.getIngredients(), recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3, 3, ingredient -> 1);
        if (requirements.isEmpty()) return null;
        return new Target(9, requirements, items -> {
            var input = CraftingInput.of(3, 3, items);
            return recipe.matches(input, player.level()) && enabledOutput(player, recipe.assemble(input, player.registryAccess()));
        }, items -> {
            menu.beginPlacingRecipe();
            try {
                for (int i = 0; i < items.size(); i++) menu.getSlot(i + 1).set(items.get(i));
            } finally {
                menu.finishPlacingRecipe(holder);
            }
        });
    }

    static boolean enabledOutput(ServerPlayer player, ItemStack output) {
        return !output.isEmpty() && output.isItemEnabled(player.level().enabledFeatures());
    }

    static List<Requirement> layout(List<Ingredient> ingredients, int width, int gridWidth, ToIntFunction<Ingredient> count) {
        if (width < 1 || width > gridWidth || ingredients.size() > width * gridWidth) return List.of();
        List<Requirement> requirements = new ArrayList<>();
        for (int i = 0; i < ingredients.size(); i++) {
            Ingredient ingredient = ingredients.get(i);
            if (ingredient.isEmpty()) continue;
            int amount = count.applyAsInt(ingredient);
            if (amount <= 0) return List.of();
            requirements.add(new Requirement(i / width * gridWidth + i % width, ingredient, amount));
        }
        return requirements;
    }

    private static boolean transfer(ServerPlayer player, AbstractContainerMenu menu, Target target, boolean maxTransfer) {
        Inventory inventory = player.getInventory();
        List<ItemStack> backpack = new ArrayList<>(INVENTORY_SIZE);
        List<ItemStack> previousGrid = new ArrayList<>(target.size());
        List<Source> sources = new ArrayList<>();
        for (int i = 0; i < INVENTORY_SIZE; i++) {
            ItemStack stack = inventory.getItem(i).copy();
            backpack.add(stack);
            sources.add(new Source(inventory, i, stack));
        }
        for (int i = 0; i < target.size(); i++) {
            var slot = menu.getSlot(i + 1);
            ItemStack stack = slot.getItem().copy();
            previousGrid.add(stack);
            sources.add(new Source(slot.container, slot.getContainerSlot(), stack));
        }
        int localSources = sources.size();

        Plan plan = plan(menu, target, sources, maxTransfer);
        if (maxTransfer || plan == null) {
            collectNearby(player, sources, target.requirements());
            plan = plan(menu, target, sources, maxTransfer);
        }
        if (plan == null) return false;

        List<ItemStack> result = new ArrayList<>(Collections.nCopies(target.size(), ItemStack.EMPTY));
        for (int i = 0; i < plan.inputs().size(); i++) {
            Requirement requirement = plan.inputs().get(i).requirement();
            Stock stock = plan.assigned()[i];
            int amount = requirement.amount() * plan.sets();
            result.set(requirement.slot(), stock.sample.copyWithCount(amount));
            stock.take(amount);
        }
        if (!target.matches().test(result)) return false;
        for (ItemStack remainder : previousGrid) {
            if (!store(backpack, remainder, inventory.getMaxStackSize())) return false;
        }

        // 容器权限事件可能改变现有物品。提交前重新核对菜单和参与的槽位。
        if (player.containerMenu != menu || !menu.stillValid(player) || !menu.getCarried().isEmpty()
            || sources.stream().anyMatch(source -> !source.isCurrent(player.serverLevel()))) {
            return false;
        }

        // 先在副本上配齐整组材料并安置旧合成格，再一次性更新容器。
        for (int i = localSources; i < sources.size(); i++) {
            Source source = sources.get(i);
            if (source.remaining().getCount() == source.original().getCount()) continue;
            source.container().setItem(source.slot(), source.remaining());
            source.container().setChanged();
        }
        for (int i = 0; i < backpack.size(); i++) inventory.setItem(i, backpack.get(i));
        inventory.setChanged();
        target.place().accept(result);
        menu.broadcastChanges();
        return true;
    }

    private static @Nullable Plan plan(AbstractContainerMenu menu, Target target, List<Source> sources, boolean maxTransfer) {
        var stocks = new LinkedHashMap<StackKey, Stock>();
        for (Source source : sources) {
            ItemStack stack = source.remaining();
            if (!stack.isEmpty()) stocks.computeIfAbsent(new StackKey(stack), key -> new Stock(stack)).add(source);
        }
        List<Input> inputs = new ArrayList<>();
        int upper = maxTransfer ? Integer.MAX_VALUE : 1;
        for (Requirement requirement : target.requirements()) {
            var slot = menu.getSlot(requirement.slot() + 1);
            List<Choice> choices = new ArrayList<>();
            int maxSets = 0;
            for (Stock stock : stocks.values()) {
                if (!requirement.matches(stock.sample)) continue;
                ItemStack sample = stock.sample.copyWithCount(requirement.amount());
                if (!slot.mayPlace(sample)) continue;
                int limit = slot.getMaxStackSize(sample) / requirement.amount();
                if (limit < 1 || stock.available < requirement.amount()) continue;
                choices.add(new Choice(stock, limit));
                maxSets = Math.max(maxSets, (int) Math.min(limit, stock.available / requirement.amount()));
            }
            if (choices.isEmpty()) return null;
            upper = Math.min(upper, maxSets);
            inputs.add(new Input(requirement, choices));
        }
        inputs.sort(Comparator.comparingInt(input -> input.choices().size()));
        Plan best = null;
        for (int lower = 1; lower <= upper; ) {
            int sets = lower + (upper - lower) / 2;
            Stock[] assigned = new Stock[inputs.size()];
            if (assign(inputs, assigned, sets, 0)) {
                best = new Plan(inputs, assigned, sets);
                if (sets == upper) break;
                lower = sets + 1;
            } else {
                upper = sets - 1;
            }
        }
        return best;
    }

    private static boolean assign(List<Input> inputs, Stock[] assigned, int sets, int index) {
        if (index == inputs.size()) return true;
        Input input = inputs.get(index);
        long amount = (long) input.requirement().amount() * sets;
        for (Choice choice : input.choices()) {
            Stock stock = choice.stock();
            if (choice.limit() < sets || stock.available < amount) continue;
            stock.available -= amount;
            assigned[index] = stock;
            boolean matched = assign(inputs, assigned, sets, index + 1);
            stock.available += amount;
            if (matched) return true;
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

    private static void collectNearby(ServerPlayer player, List<Source> sources, List<Requirement> requirements) {
        ServerLevel level = player.serverLevel();
        BlockPos center = player.blockPosition();
        Set<BlockPos> collected = new HashSet<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RANGE, -RANGE, -RANGE), center.offset(RANGE, RANGE, RANGE))) {
            if (collected.contains(pos) || !level.hasChunkAt(pos)) continue;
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
                        || otherChest.getLootTable() != null
                        || !canAccess(player, pos, container) || !canAccess(player, other, otherChest)) continue;
                    collectSources(container, sources, requirements);
                    collectSources(otherChest, sources, requirements);
                    collected.add(pos.immutable());
                    collected.add(other);
                    continue;
                }
            } else if (!state.is(Blocks.BARREL) || !(container instanceof BarrelBlockEntity)) {
                continue;
            }
            if (!canAccess(player, pos, container)) continue;
            collectSources(container, sources, requirements);
        }
    }

    private static void collectSources(Container container, List<Source> sources, List<Requirement> requirements) {
        for (int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if (!stack.isEmpty() && requirements.stream().anyMatch(requirement -> requirement.matches(stack))) {
                sources.add(new Source(container, i, stack.copy()));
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

    record Target(int size, List<Requirement> requirements, Predicate<List<ItemStack>> matches,
                  Consumer<List<ItemStack>> place) {
    }

    record Requirement(int slot, Ingredient ingredient, int amount) {
        boolean matches(ItemStack stack) {
            return ingredient.test(stack.getCount() == amount ? stack : stack.copyWithCount(amount));
        }
    }

    private record Input(Requirement requirement, List<Choice> choices) {
    }

    private record Choice(Stock stock, int limit) {
    }

    private record Plan(List<Input> inputs, Stock[] assigned, int sets) {
    }

    private record StackKey(ItemStack stack) {
        @Override
        public boolean equals(Object other) {
            return other instanceof StackKey key && ItemStack.isSameItemSameComponents(stack, key.stack);
        }

        @Override
        public int hashCode() {
            return ItemStack.hashItemAndComponents(stack);
        }
    }

    private static final class Stock {
        private final ItemStack sample;
        private final List<Source> sources = new ArrayList<>();
        private long available;

        private Stock(ItemStack sample) {
            this.sample = sample.copyWithCount(1);
        }

        private void add(Source source) {
            sources.add(source);
            available += source.remaining().getCount();
        }

        private void take(int amount) {
            for (Source source : sources) {
                int taken = Math.min(amount, source.remaining().getCount());
                source.remaining().shrink(taken);
                amount -= taken;
                if (amount == 0) break;
            }
        }
    }
}
