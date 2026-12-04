package org.confluence.better_experience.module.worldoptions;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.confluence.better_experience.Better_experience;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PortableBuffStations {
    public static final DataMapType<Item, List<ResourceLocation>> EFFECTS = DataMapType.builder(
        Better_experience.space("portable_buff_stations"), Registries.ITEM, ResourceLocation.CODEC.listOf()).build();

    private PortableBuffStations() {
    }

    public static void tick(ServerPlayer player) {
        if (!player.isAlive() || player.isSpectator() || player.tickCount % 20 != 0) return;
        Set<ResourceLocation> effects = new HashSet<>();
        for (var stack : player.getInventory().items) {
            if (stack.isEmpty()) continue;
            var entry = stack.getItemHolder().getData(EFFECTS);
            if (entry != null) effects.addAll(entry);
        }
        // 移出背包后，随身提供的短时增益自然到期。
        for (ResourceLocation id : effects) {
            BuiltInRegistries.MOB_EFFECT.getHolder(id)
                .filter(effect -> effect.value().getCategory() == MobEffectCategory.BENEFICIAL)
                .ifPresent(effect -> refresh(player, effect));
        }
    }

    private static void refresh(ServerPlayer player, Holder<MobEffect> effect) {
        player.addEffect(new MobEffectInstance(effect, 40));
    }
}
