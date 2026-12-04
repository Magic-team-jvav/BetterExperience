package org.confluence.better_experience.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FletchingTableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.confluence.better_experience.menu.WoodenArrowMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FletchingTableBlock.class)
public abstract class FletchingTableMixin {
    @Inject(method = "useWithoutItem", at = @At("HEAD"), cancellable = true)
    private void betterExperience$openArrowTable(BlockState state, Level level, BlockPos pos, Player player,
                                                 BlockHitResult hit, CallbackInfoReturnable<InteractionResult> callback) {
        if (!state.is(Blocks.FLETCHING_TABLE) || !WoodenArrowMenu.enabled(level)) return;

        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                (id, inventory, opener) -> new WoodenArrowMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
                Component.translatable(state.getBlock().getDescriptionId())));
        }
        callback.setReturnValue(InteractionResult.sidedSuccess(level.isClientSide));
    }
}
