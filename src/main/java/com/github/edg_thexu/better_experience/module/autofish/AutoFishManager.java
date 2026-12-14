package com.github.edg_thexu.better_experience.module.autofish;

import com.github.edg_thexu.better_experience.intergration.OptionalMod;
import com.github.edg_thexu.better_experience.mixed.IFishingHook;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.mod.common.entity.fishing.FishingSession;
import org.confluence.terra_curio.common.item.curio.BaseCurioItem;

import javax.annotation.Nullable;
import java.util.List;

public class AutoFishManager {
    public static int bobberVariant(ItemStack accessory) {
        if (!OptionalMod.CONFLUENCE.isLoaded() || !OptionalMod.TERRA_CURIO.isLoaded() || accessory.isEmpty()) return -1;
        return accessory.getItem() instanceof org.confluence.mod.common.item.accessory.FishingBobber bobber
            ? bobber.variant.getId() : -1;
    }

    public static List<ItemStack> catchItems(ServerPlayer player, ServerLevel level, BlockPos machine,
                                             Vec3 target, ItemStack pole, ItemStack bait, ItemStack accessory) {
        return OptionalMod.CONFLUENCE.isLoaded()
            ? catchWithConfluence(player, level, machine, target, pole, bait, accessory)
            : catchVanilla(player, level, machine, target, pole);
    }

    private static List<ItemStack> catchVanilla(ServerPlayer player, ServerLevel level, BlockPos machine,
                                                Vec3 target, ItemStack pole) {
        var previousHook = player.fishing;
        FishingHook hook = null;
        try {
            float power = computeFishingPower(null, pole, null, null);
            hook = new FishingHook(player, level, (int) power, 5);
            var simulation = (IFishingHook) hook;
            simulation.betterExperience$setSimulation(true);
            simulation.betterExperience$setPos(Vec3.atCenterOf(machine));
            hook.setPos(target);
            hook.nibble = 10;
            player.fishing = hook;
            hook.retrieve(pole);
            return simulation.betterExperience$getItems().stream().map(ItemStack::copy).toList();
        } finally {
            if (hook != null) hook.discard();
            player.fishing = previousHook;
        }
    }

    private static List<ItemStack> catchWithConfluence(ServerPlayer player, ServerLevel level, BlockPos machine,
                                                       Vec3 target, ItemStack pole, ItemStack bait, ItemStack accessory) {
        var previousHook = player.fishing;
        FishingHook hook = null;
        try {
            float power = computeFishingPower(null, pole, bait.isEmpty() ? null : bait.getItem(), accessory);
            hook = pole.getItem() instanceof org.confluence.mod.common.item.fishing.AbstractFishingPole fishingPole
                ? fishingPole.getHook(pole, player, level, (int) power, 5)
                : new FishingHook(player, level, (int) power, 5);
            var simulation = (IFishingHook) hook;
            simulation.betterExperience$setSimulation(true);
            simulation.betterExperience$setPos(Vec3.atCenterOf(machine));
            hook.setPos(target);
            hook.nibble = 10;
            player.fishing = hook;
            FishingHook machineHook = hook;
            FishingSession session = new FishingSession(pole, bait.copyWithCount(1), owner -> owner.fishing == machineHook && simulation.betterExperience$isSimulation());
            org.confluence.mod.mixed.IFishingHook.of(hook).confluence$setFishingSession(session);
            hook.retrieve(pole);
            return simulation.betterExperience$getItems().stream().map(ItemStack::copy).toList();
        } finally {
            if (hook != null) hook.discard();
            player.fishing = previousHook;
        }
    }

    /**
     * 计算渔力
     *
     * @param player 玩家
     * @param pole   钓竿
     * @param bait   鱼饵
     * @param curios 饰品
     * @return 渔力
     */
    public static float computeFishingPower(@Nullable Player player, @Nullable ItemStack pole, @Nullable Item bait, @Nullable ItemStack curios) {

        // 人物属性
        float base = 2 + (pole == null || pole.isEmpty() ? 0 : luckOfTheSea(pole));
        if (player != null && OptionalMod.CONFLUENCE.isLoaded()) {
            base += (float) player.getAttributeValue(ConfluenceMagicLib.FISHING_POWER);
        }

        // 汇流钓竿使用独立渔力属性，原版装备继续使用幸运属性。
        if (pole != null && OptionalMod.CONFLUENCE.isLoaded()
            && pole.getItem() instanceof org.confluence.mod.common.item.fishing.AbstractFishingPole fishingPole) {
            base += fishingPole.getFishingPower();
        }
        float multiplier = 0;
        if (pole != null) {
            for (var modifier : pole.getAttributeModifiers(net.minecraft.world.entity.EquipmentSlot.MAINHAND).get(Attributes.LUCK)) {
                if (modifier.getOperation() == AttributeModifier.Operation.ADDITION)
                    base += (float) modifier.getAmount();
                else if (modifier.getOperation() == AttributeModifier.Operation.MULTIPLY_TOTAL)
                    multiplier += (float) modifier.getAmount();
            }
        }

        // 鱼饵加成
        float bounds = 1 + (bait == null ? 0 : (OptionalMod.CONFLUENCE.isLoaded() && bait instanceof org.confluence.mod.common.item.fishing.IBait value ? value.getBaitBonus() : 0));
        // 饰品加成
        float curiosBonus = 0;
        if (curios != null && OptionalMod.CONFLUENCE.isLoaded() && OptionalMod.TERRA_CURIO.isLoaded()
            && curios.getItem() instanceof BaseCurioItem curio) {
            curiosBonus = (float) curio.getAttributeModifiers(curios).entries().stream()
                .filter(entry -> entry.getKey() == ConfluenceMagicLib.FISHING_POWER.get())
                .mapToDouble(entry -> entry.getValue().getAmount())
                .sum();
        }
        return (base + curiosBonus) * (bounds + multiplier);
    }

    private static int luckOfTheSea(ItemStack stack) {
        return stack.getEnchantmentLevel(Enchantments.FISHING_LUCK);
    }
}
