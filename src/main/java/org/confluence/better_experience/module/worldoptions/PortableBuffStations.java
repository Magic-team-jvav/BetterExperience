package org.confluence.better_experience.module.worldoptions;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.intergration.OptionalMod;
import org.confluence.better_experience.module.autopotion.ForbiddenConfig;
import org.confluence.mod.common.block.functional.EffectiveCandleBlock;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.block.FunctionalBlocks;

import java.util.List;
import java.util.Map;

public final class PortableBuffStations {
    public static final DataMapType<Item, List<ResourceLocation>> EFFECTS = DataMapType.builder(
        Better_experience.space("portable_buff_stations"), Registries.ITEM, ResourceLocation.CODEC.listOf()).build();

    private PortableBuffStations() {
    }

    public static void collect(ItemStack stack, Map<Holder<MobEffect>, Integer> effects) {
        if (stack.isEmpty() || ForbiddenConfig.getInstance().isItemForbidden(stack.getItem())) return;
        // 数据包可以覆盖汇流方块的默认效果，空列表表示不提供增益。
        var configured = stack.getItemHolder().getData(EFFECTS);
        if (configured != null) {
            for (var id : configured) {
                BuiltInRegistries.MOB_EFFECT.getHolder(id)
                    .filter(effect -> effect.value().getCategory() == MobEffectCategory.BENEFICIAL)
                    .ifPresent(effect -> add(effects, effect, 0));
            }
            return;
        }
        if (!OptionalMod.CONFLUENCE.isLoaded()) return;
        if (stack.getItem() instanceof EffectiveCandleBlock.BItem candle) {
            for (var data : candle.effectData) {
                var effect = data.effect();
                if (effect.value().getCategory() != MobEffectCategory.HARMFUL
                    || effect == ModEffects.WATER_CANDLE || effect == ModEffects.PEACE_CANDLE) {
                    add(effects, effect, data.amplifier());
                }
            }
        } else if (stack.is(FunctionalBlocks.LIFE_CAMPFIRE.asItem())) {
            add(effects, ModEffects.COZY_FIRE, 0);
        }
    }

    private static void add(Map<Holder<MobEffect>, Integer> effects, Holder<MobEffect> effect, int amplifier) {
        var config = ForbiddenConfig.getInstance();
        if (effect.value().isInstantenous() || config.isEffectForbidden(effect.value(), amplifier)
            || effect.getKey() != null && config.isModForbidden(effect.getKey().location().getNamespace())) return;
        effects.merge(effect, amplifier, Math::max);
    }
}
