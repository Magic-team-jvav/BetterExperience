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
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.init.ModBlocks;
import org.confluence.better_experience.intergration.confluence.ConfluenceCoins;
import org.confluence.mod.common.component.ValueComponent;
import org.confluence.mod.common.init.ModTags;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;

import static net.minecraft.world.level.block.ChestBlock.FACING;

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
            if (!(level instanceof ServerLevel server) || machine.owner == null) return;
            int interval = CommonConfig.AUTO_SELL_INTERVAL.get();
            if ((server.getGameTime() + pos.hashCode()) % interval != 0 || machine.goods.isEmpty()) return;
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
                if (ConfluenceCoins.depositSale(player, (long) price * count)) {
                    inventory.removeItem(slot, count);
                    return;
                }
                if (count > 1 && ConfluenceCoins.depositSale(player, price)) {
                    inventory.removeItem(slot, 1);
                    return;
                }
            }
        }

        public AutoSellBlockEntity(BlockPos pos, BlockState blockState) {
            super(ModBlocks.AUTO_SELL_BLOCK_ENTITY.get(), pos, blockState);
            goods.addListener(ignored -> setChanged());
        }
    }
}
