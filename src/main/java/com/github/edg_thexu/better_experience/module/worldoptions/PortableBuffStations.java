package com.github.edg_thexu.better_experience.module.worldoptions;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.intergration.confluence.ConfluenceHelper;
import com.github.edg_thexu.better_experience.module.autopotion.ForbiddenConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.confluence.mod.common.block.functional.EffectiveCandleBlock;
import org.confluence.mod.common.init.ModEffects;
import org.confluence.mod.common.init.block.FunctionalBlocks;
import org.mesdag.portlib.datamap.PortDataMapType;

import java.util.List;
import java.util.Map;

public final class PortableBuffStations {
    public static final PortDataMapType<Item, List<ResourceLocation>> EFFECTS = PortDataMapType.builder(Better_experience.space("portable_buff_stations"), Registries.ITEM, ResourceLocation.CODEC.listOf()).build();

    private PortableBuffStations() {
    }

    public static void collect(ItemStack stack, Map<MobEffect, Integer> effects) {
        if (stack.isEmpty() || ForbiddenConfig.getInstance().isItemForbidden(stack.getItem())) return;
        var configured = stack.getItemHolder().getData(EFFECTS);
        if (configured != null) {
            for (var id : configured) {
                BuiltInRegistries.MOB_EFFECT.getOptional(id).filter(effect -> effect.getCategory() == MobEffectCategory.BENEFICIAL)
                    .ifPresent(effect -> add(effects, effect, 0));
            }
        } else if (ConfluenceHelper.isLoaded()) Linked.collect(stack, effects);
    }

    private static void add(Map<MobEffect, Integer> effects, MobEffect effect, int amplifier) {
        var config = ForbiddenConfig.getInstance();
        if (effect.isInstantenous() || config.isEffectForbidden(effect, amplifier)
            || config.isModForbidden(BuiltInRegistries.MOB_EFFECT.getKey(effect).getNamespace())) return;
        effects.merge(effect, amplifier, Math::max);
    }

    private static final class Linked {
        static void collect(ItemStack stack, Map<MobEffect, Integer> effects) {
            if (stack.getItem() instanceof EffectiveCandleBlock.BItem candle) {
                for (var data : candle.effectData) {
                    var effect = data.effect().get();
                    if (effect.getCategory() != MobEffectCategory.HARMFUL || effect == ModEffects.WATER_CANDLE.get() || effect == ModEffects.PEACE_CANDLE.get()) {
                        add(effects, effect, data.amplifier());
                    }
                }
            } else if (stack.is(FunctionalBlocks.LIFE_CAMPFIRE.get().asItem())) {
                add(effects, ModEffects.COZY_FIRE.get(), 0);
            }
        }
    }
}
