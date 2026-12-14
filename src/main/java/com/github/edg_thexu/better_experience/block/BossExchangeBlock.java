package com.github.edg_thexu.better_experience.block;

import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.intergration.confluence.BossBagTrades;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public final class BossExchangeBlock extends Block {
    private final boolean sellsBags;

    public BossExchangeBlock(Properties properties, boolean sellsBags) {
        super(properties);
        this.sellsBags = sellsBags;
    }

    private boolean enabled() {
        return (sellsBags ? CommonConfig.BOSS_BAG_SHOP : CommonConfig.BOSS_EXCHANGE).get();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel) {
            if (!enabled()) {
                player.displayClientMessage(Component.translatable(getDescriptionId() + ".disabled"), true);
                return InteractionResult.CONSUME;
            }
            openExchange(serverLevel, pos, player);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private void openExchange(ServerLevel level, BlockPos pos, Player player) {
        MerchantOffers offers = sellsBags ? BossBagTrades.purchases(level, pos) : BossBagTrades.exchanges(level, pos, player);
        if (sellsBags && offers.isEmpty()) {
            player.displayClientMessage(Component.translatable("better_experience.boss_bag_shop.empty"), true);
            return;
        }
        ExchangeMerchant merchant = new ExchangeMerchant(player, offers);
        ContainerLevelAccess access = ContainerLevelAccess.create(level, pos);
        player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new MerchantMenu(id, inventory, merchant) {
            @Override
            public boolean stillValid(Player player) {
                return enabled() && super.stillValid(player)
                    && stillValid(access, player, BossExchangeBlock.this);
            }

            @Override
            public ItemStack quickMoveStack(Player player, int index) {
                if (index != RESULT_SLOT) return super.quickMoveStack(player, index);
                // 原版交易音效要求商家是实体，兑换台改由交易回调播放声音。
                var slot = getSlot(index);
                ItemStack stack = slot.getItem();
                if (stack.isEmpty()) return ItemStack.EMPTY;
                ItemStack result = stack.copy();
                if (!moveItemStackTo(stack, RESULT_SLOT + 1, slots.size(), true)) return ItemStack.EMPTY;
                slot.setByPlayer(ItemStack.EMPTY);
                slot.onTake(player, result);
                return result;
            }
        }, Component.translatable(getDescriptionId()))).ifPresent(id ->
            player.sendMerchantOffers(id, merchant.getOffers(), 0, 0, false, false));
    }

    private static final class ExchangeMerchant implements Merchant {
        private final MerchantOffers offers;
        private @Nullable Player player;

        ExchangeMerchant(Player player, MerchantOffers offers) {
            this.player = player;
            this.offers = offers;
        }

        @Override
        public void setTradingPlayer(@Nullable Player player) {
            this.player = player;
        }

        @Override
        public @Nullable Player getTradingPlayer() {
            return player;
        }

        @Override
        public MerchantOffers getOffers() {
            return offers;
        }

        @Override
        public void overrideOffers(MerchantOffers offers) {
        }

        @Override
        public void notifyTrade(MerchantOffer offer) {
            offer.increaseUses();
            if (player != null)
                player.playNotifySound(getNotifyTradeSound(), net.minecraft.sounds.SoundSource.BLOCKS, 0.7F, 1.0F);
        }

        @Override
        public void notifyTradeUpdated(ItemStack stack) {
        }

        @Override
        public int getVillagerXp() {
            return 0;
        }

        @Override
        public void overrideXp(int xp) {
        }

        @Override
        public boolean showProgressBar() {
            return false;
        }

        @Override
        public SoundEvent getNotifyTradeSound() {
            return SoundEvents.EXPERIENCE_ORB_PICKUP;
        }

        @Override
        public boolean isClientSide() {
            return false;
        }
    }
}
