package org.confluence.better_experience.module.worldoptions;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.confluence.better_experience.module.potionbag.PotionEffectRules;

import java.util.HashMap;
import java.util.Map;

public final class ExpandedStacking {
    public static final int MAX_COUNT = 9999;
    private static final int MAX_OVERRIDES = 4096;

    private ExpandedStacking() {
    }

    public record Limits(int bulkLimit, Map<ResourceLocation, Integer> overrides) {
        public static final Limits DEFAULT = new Limits(0, Map.of());
        public static final StreamCodec<FriendlyByteBuf, Limits> STREAM_CODEC = StreamCodec.of((buf, limits) -> {
            buf.writeVarInt(limits.bulkLimit);
            buf.writeVarInt(limits.overrides.size());
            limits.overrides.forEach((id, count) -> {
                buf.writeResourceLocation(id);
                buf.writeVarInt(count);
            });
        }, buf -> {
            int bulkLimit = buf.readVarInt();
            int size = buf.readVarInt();
            if (size < 0 || size > MAX_OVERRIDES) throw new IllegalArgumentException("Invalid stack limits size");
            var overrides = new HashMap<ResourceLocation, Integer>();
            for (int i = 0; i < size; i++) overrides.put(buf.readResourceLocation(), buf.readVarInt());
            return new Limits(bulkLimit, overrides);
        });

        public Limits {
            overrides = Map.copyOf(overrides);
        }

        public Limits withOverride(ResourceLocation id, int count) {
            var updated = new HashMap<>(overrides);
            if (count == 0) updated.remove(id);
            else updated.put(id, count);
            return new Limits(bulkLimit, updated);
        }

        public boolean valid() {
            return bulkLimit >= 0 && bulkLimit <= MAX_COUNT && overrides.size() <= MAX_OVERRIDES
                && overrides.values().stream().allMatch(count -> count > 0 && count <= MAX_COUNT);
        }
    }

    public static boolean enabled() {
        return WorldOptions.enabled(WorldOptions.Feature.EXPANDED_STACKS);
    }

    public static int originalLimit(ItemStack stack) {
        return stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1);
    }

    public static boolean supports(ItemStack stack, int original) {
        return !stack.isEmpty() && !stack.isDamageableItem() && (original > 1 || PotionEffectRules.isPotion(stack));
    }

    public static boolean usesLargeGroundPiles(ItemStack stack) {
        int original = originalLimit(stack);
        if (!supports(stack, original)) return false;
        int effective = stack.getMaxStackSize();
        return effective > 64 || enabled() && effective > original;
    }

    public static int limit(ItemStack stack, int original) {
        var options = WorldOptions.currentValues();
        if (!options.enabled(WorldOptions.Feature.EXPANDED_STACKS) || !supports(stack, original)) return original;

        // 升级槽位可以容纳多组物品，槽内数量不能决定物品本身的堆叠上限。
        var limits = options.stackLimits();
        int requested = limits.overrides().getOrDefault(BuiltInRegistries.ITEM.getKey(stack.getItem()), limits.bulkLimit());
        return requested > 0 ? requested : original;
    }
}
