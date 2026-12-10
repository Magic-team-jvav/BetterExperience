package org.confluence.better_experience.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.items.wrapper.InvWrapper;
import org.confluence.better_experience.init.ModBlocks;
import org.confluence.mod.common.attachment.ExtraInventory;
import org.confluence.mod.common.component.ValueComponent;
import org.confluence.mod.common.init.ModAttachmentTypes;
import org.confluence.mod.common.init.ModTags;
import org.confluence.mod.util.PlayerUtils;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.ToIntFunction;

import static net.minecraft.world.level.block.ChestBlock.FACING;
import static org.confluence.mod.common.item.common.CoinItem.UPGRADES_COUNT;

public class AutoSellBlock extends BaseEntityBlock {
    public AutoSellBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));

    }

    public static final MapCodec<AutoSellBlock> CODEC = simpleCodec(AutoSellBlock::new);
    public static final EnumProperty<ChestType> TYPE = BlockStateProperties.CHEST_TYPE;

    @Override
    protected @NotNull MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public @NotNull RenderShape getRenderShape(@NotNull BlockState pState) {
        return RenderShape.MODEL;
    }


    @Override
    public @Nullable BlockEntity newBlockEntity(@NotNull BlockPos blockPos, @NotNull BlockState blockState) {
        return new AutoSellBlockEntity(blockPos, blockState);
    }

    @Override
    protected void onRemove(@NotNull BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull BlockState newState, boolean isMoving) {
        if (!level.isClientSide && !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof AutoSellBlockEntity machine) {
            Containers.dropContents(level, pos, machine.goods);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    protected @NotNull ItemInteractionResult useItemOn(@NotNull ItemStack stack, BlockState state, @NotNull Level level, @NotNull BlockPos pos, @NotNull Player player, @NotNull InteractionHand hand, @NotNull BlockHitResult hitResult) {
        if (state.hasBlockEntity()) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (!level.isClientSide && entity instanceof AutoSellBlockEntity entity1) {
                if (!player.getUUID().equals(entity1.owner)) {
                    player.displayClientMessage(Component.translatable("better_experience.auto_sell.owner_only"), true);
                    return ItemInteractionResult.SUCCESS;
                }
                player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> ChestMenu.threeRows(id, inventory, entity1.goods), Component.translatable(ModBlocks.AUTO_SELL_BLOCK.get().getDescriptionId())));
            }
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, TYPE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext placeContext) {
        return defaultBlockState()
            .setValue(TYPE, ChestType.SINGLE)
            .setValue(FACING, placeContext.getHorizontalDirection().getOpposite());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player && level.getBlockEntity(pos) instanceof AutoSellBlockEntity machine) {
            machine.owner = placer.getUUID();
            machine.setChanged();
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.AUTO_SELL_BLOCK_ENTITY.get(), AutoSellBlockEntity::sell);
    }

    public static class AutoSellBlockEntity extends BlockEntity {
        private @Nullable UUID owner;
        private final SimpleContainer goods = new SimpleContainer(27) {
            @Override
            public boolean stillValid(Player player) {
                return player.getUUID().equals(owner) && Container.stillValidBlockEntity(AutoSellBlockEntity.this, player);
            }

            @Override
            public boolean canPlaceItem(int slot, ItemStack stack) {
                return !stack.is(ModTags.Items.COINS) && ValueComponent.getValue(stack.copyWithCount(1), 0) > 0;
            }
        };
        public final InvWrapper automation = new InvWrapper(goods) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }

            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                return owner == null ? stack : super.insertItem(slot, stack, simulate);
            }
        };

        @Override
        protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.saveAdditional(tag, registries);
            if (owner != null) tag.putUUID("Owner", owner);
            ContainerHelper.saveAllItems(tag, goods.getItems(), registries);
        }

        @Override
        protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
            super.loadAdditional(tag, registries);
            owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
            ContainerHelper.loadAllItems(tag, goods.getItems(), registries);
        }

        private static void sell(Level level, BlockPos pos, BlockState state, AutoSellBlockEntity machine) {
            if (!(level instanceof ServerLevel server) || level.getGameTime() % 64 != 0 || machine.owner == null || machine.goods.isEmpty())
                return;
            Player seller = server.getServer().getPlayerList().getPlayer(machine.owner);
            if (seller != null) sellStack(machine.goods, seller);
        }

        private static void sellStack(SimpleContainer inventory, Player player) {
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack goods = inventory.getItem(slot);
                if (goods.isEmpty() || goods.is(ModTags.Items.COINS)) continue;
                int price = ValueComponent.getValue(goods.copyWithCount(1), 0);
                if (price <= 0) continue;

                int count = goods.getCount();
                if (deposit(player, (long) price * count)) {
                    inventory.removeItem(slot, count);
                    return;
                }
                if (count > 1 && deposit(player, price)) {
                    inventory.removeItem(slot, 1);
                    return;
                }
            }
        }

        private static boolean deposit(Player player, long amount) {
            var extra = ExtraInventory.of(player);
            var coinSlots = new ArrayList<>(extra.getAllCoins());

            // 在副本上计算进位，整笔收入能存下时才更新实际槽位。
            long remaining = mergeCoins(coinSlots, amount, ItemStack::getMaxStackSize);
            if (remaining > 0) {
                var bank = player.getData(ModAttachmentTypes.PIGGY_BANK);
                var bankSlots = new ArrayList<ItemStack>(bank.getContainerSize());
                for (int i = 0; i < bank.getContainerSize(); i++) bankSlots.add(bank.getItem(i));
                if (mergeCoins(bankSlots, remaining, bank::getMaxStackSize) != 0) return false;
                for (int i = 0; i < bankSlots.size(); i++) {
                    if (!ItemStack.matches(bank.getItem(i), bankSlots.get(i)))
                        bank.setItemNoUpdate(i, bankSlots.get(i));
                }
                bank.setChanged();
            }
            for (int i = 0; i < coinSlots.size(); i++) {
                if (!ItemStack.matches(extra.getCoins(i), coinSlots.get(i))) extra.setCoins(i, coinSlots.get(i));
            }
            return true;
        }

        private static long mergeCoins(List<ItemStack> slots, long amount, ToIntFunction<ItemStack> stackLimit) {
            for (int i = 0; i < slots.size(); i++) {
                ItemStack stack = slots.get(i);
                if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) continue;
                long value = coinValue(stack.getItem());
                if (value == 0) continue;
                amount += value * stack.getCount();
                slots.set(i, ItemStack.EMPTY);
            }
            int slot = 0;
            for (var entry : PlayerUtils.decodeCoin(amount).platinum2CopperEntries()) {
                int count = entry.getIntValue();
                if (count == 0) continue;
                ItemStack coin = new ItemStack(entry.getKey());
                int limit = stackLimit.applyAsInt(coin);
                long value = coinValue(entry.getKey());
                while (count > 0) {
                    while (slot < slots.size() && !slots.get(slot).isEmpty()) slot++;
                    if (slot == slots.size()) return amount;
                    int moved = Math.min(count, limit);
                    slots.set(slot++, coin.copyWithCount(moved));
                    count -= moved;
                    amount -= moved * value;
                }
            }
            return amount;
        }

        private static long coinValue(Item item) {
            return switch (PlayerUtils.COIN_2_INDEX.applyAsInt(item)) {
                case 0 -> (long) UPGRADES_COUNT * UPGRADES_COUNT * UPGRADES_COUNT;
                case 1 -> (long) UPGRADES_COUNT * UPGRADES_COUNT;
                case 2 -> UPGRADES_COUNT;
                case 3 -> 1;
                default -> 0;
            };
        }

        public AutoSellBlockEntity(BlockPos pos, BlockState blockState) {
            super(ModBlocks.AUTO_SELL_BLOCK_ENTITY.get(), pos, blockState);
            goods.addListener(ignored -> setChanged());
        }
    }
}
