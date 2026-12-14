package com.github.edg_thexu.better_experience.item;

import com.github.edg_thexu.better_experience.menu.ShimmerMenu;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public final class ShimmerShip extends Item {
    private static final String UNLOCKED = "better_experience:shimmer_unlocked";

    public ShimmerShip(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @org.jetbrains.annotations.Nullable net.minecraft.world.level.Level context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("better_experience.shimmer.ship_hint"));
    }

    public static boolean unlocked(Player player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(UNLOCKED);
    }

    public static void open(Player player) {
        if (unlocked(player)) {
            player.openMenu(new SimpleMenuProvider((id, inventory, opener) -> new ShimmerMenu(id, inventory),
                Component.translatable("better_experience.shimmer.title")));
        } else {
            player.displayClientMessage(Component.translatable("better_experience.shimmer.locked"), true);
        }
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (!unlocked(player)) {
                var persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
                persisted.putBoolean(UNLOCKED, true);
                player.getPersistentData().put(Player.PERSISTED_NBT_TAG, persisted);
                stack.shrink(1);
                player.displayClientMessage(Component.translatable("better_experience.shimmer.unlocked"), true);
            } else {
                player.displayClientMessage(Component.translatable("better_experience.shimmer.already_unlocked"), true);
            }

        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
