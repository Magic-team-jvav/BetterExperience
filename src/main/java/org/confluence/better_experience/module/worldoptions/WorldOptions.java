package org.confluence.better_experience.module.worldoptions;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.fml.util.thread.EffectiveSide;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import org.confluence.better_experience.config.CommonConfig;
import org.confluence.better_experience.init.ModDataMaps;
import org.confluence.better_experience.module.antirage.AntiRageSettings;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

// 同一存档的所有维度共享服务端设置。
public final class WorldOptions extends SavedData {
    private static final Factory<WorldOptions> FACTORY = new Factory<>(WorldOptions::new, WorldOptions::load);
    private Values values = Values.DEFAULT;
    private static volatile Values clientValues = Values.DEFAULT;

    public enum Feature {
        FREE_ANCHOR("free_anchor"),
        INSTANT_SMELTING("instant_smelting"),
        INSTANT_BREWING("instant_brewing"),
        UNBREAKABLE_EYES("unbreakable_eyes"),
        FAIR_TRADES("fair_trades"),
        PROTECTED_PETS("protected_pets"),
        REUSABLE_TEMPLATES("reusable_templates"),
        HUNGRY_SPRINTING("hungry_sprinting"),
        FULL_SPEED_BOWS("full_speed_bows"),
        LEATHER_RECIPE("leather_recipe"),
        ENCHANTED_APPLE_RECIPE("enchanted_apple_recipe"),
        AMMO_SAVER("ammo_saver"),
        PORTABLE_BUFF_STATIONS("portable_buff_stations"),
        AUTO_FISHING("auto_fishing"),
        WOODEN_ARROW_TABLE("wooden_arrow_table"),
        EXPANDED_STACKS("expanded_stacks"),
        ANTI_RAGE("anti_rage"),
        KEEP_INVENTORY("keep_inventory", GameRules.RULE_KEEPINVENTORY),
        MOB_PROTECTION("mob_protection"),
        FIRE_TICK("fire_tick", GameRules.RULE_DOFIRETICK),
        DAYLIGHT_CYCLE("daylight_cycle", GameRules.RULE_DAYLIGHT),
        WEATHER_CYCLE("weather_cycle", GameRules.RULE_WEATHER_CYCLE),
        SPAWN_ADJUSTMENTS("spawn_adjustments");

        private final String key;

        private final @Nullable GameRules.Key<GameRules.BooleanValue> gameRule;

        Feature(String key) {
            this(key, null);
        }

        Feature(String key, @Nullable GameRules.Key<GameRules.BooleanValue> gameRule) {
            this.key = key;
            this.gameRule = gameRule;
        }

        public int bit() {
            return 1 << ordinal();
        }

        public boolean delegated() {
            return gameRule != null || this == ANTI_RAGE;
        }

        public String key() {
            return key;
        }
    }

    public record Values(int flags, ExpandedStacking.Limits stackLimits, Set<ResourceLocation> protectedMobs) {
        public Values(int flags) {
            this(flags, ExpandedStacking.Limits.DEFAULT, Set.of());
        }

        public static final Values DEFAULT = new Values(Feature.AUTO_FISHING.bit() | Feature.WOODEN_ARROW_TABLE.bit()
            | Feature.SPAWN_ADJUSTMENTS.bit());
        private static final Set<ResourceLocation> SUPPORTED_PROTECTIONS = Arrays.stream(MobGriefingProtection.Rule.values())
            .map(rule -> rule.mob).collect(java.util.stream.Collectors.toUnmodifiableSet());
        private static final int ALLOWED_FLAGS = -1 >>> (Integer.SIZE - Feature.values().length);
        public static final StreamCodec<FriendlyByteBuf, Values> STREAM_CODEC =
            StreamCodec.of((buf, value) -> {
                buf.writeVarInt(value.flags);
                ExpandedStacking.Limits.STREAM_CODEC.encode(buf, value.stackLimits);
                buf.writeVarInt(value.protectedMobs.size());
                value.protectedMobs.forEach(buf::writeResourceLocation);
            }, buf -> {
                int flags = buf.readVarInt();
                var limits = ExpandedStacking.Limits.STREAM_CODEC.decode(buf);
                int count = buf.readVarInt();
                if (count < 0 || count > SUPPORTED_PROTECTIONS.size())
                    throw new IllegalArgumentException("Invalid mob protection list size");
                var mobs = new HashSet<ResourceLocation>();
                for (int i = 0; i < count; i++) mobs.add(buf.readResourceLocation());
                return new Values(flags, limits, mobs);
            });

        public Values {
            protectedMobs = Set.copyOf(protectedMobs);
        }

        public Values withStackLimits(ExpandedStacking.Limits limits) {
            return new Values(flags, limits, protectedMobs);
        }

        public Values withProtectedMobs(Set<ResourceLocation> mobs) {
            return new Values(flags, stackLimits, mobs);
        }

        public boolean enabled(Feature feature) {
            return (flags & (1 << feature.ordinal())) != 0;
        }

        public Values with(Feature feature, boolean enabled) {
            int bit = 1 << feature.ordinal();
            return new Values(enabled ? flags | bit : flags & ~bit, stackLimits, protectedMobs);
        }

        public boolean valid() {
            return (flags & ~ALLOWED_FLAGS) == 0 && stackLimits.valid() && SUPPORTED_PROTECTIONS.containsAll(protectedMobs);
        }
    }

    public static WorldOptions get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "better_experience_world_options");
    }

    public static boolean enabled(Level level, Feature feature) {
        if (level.isClientSide) return clientEnabled(feature);
        return level instanceof ServerLevel serverLevel && get(serverLevel.getServer()).values.enabled(feature);
    }

    public static boolean enabled(Feature feature) {
        return currentValues().enabled(feature);
    }

    public static Values currentValues() {
        if (EffectiveSide.get().isClient()) return clientValues;
        var server = ServerLifecycleHooks.getCurrentServer();
        return server != null && server.overworld() != null ? get(server).values : Values.DEFAULT;
    }

    public static boolean clientEnabled(Feature feature) {
        return clientValues.enabled(feature);
    }

    public static void acceptClientValues(Values values) {
        if (values.valid()) clientValues = values;
    }

    public Values values() {
        return values;
    }

    public Values snapshot(MinecraftServer server) {
        Values snapshot = values.with(Feature.ANTI_RAGE, CommonConfig.ANTI_RAGE_MODE.get());
        for (Feature feature : Feature.values()) {
            if (feature.gameRule != null) {
                snapshot = snapshot.with(feature, server.getGameRules().getBoolean(feature.gameRule));
            }
        }
        return snapshot;
    }

    public void applyDelegated(ServerPlayer player, Values requested, int changed) {
        for (Feature feature : Feature.values()) {
            if ((changed & feature.bit()) == 0) continue;
            if (feature.gameRule != null) {
                var rule = player.server.getGameRules().getRule(feature.gameRule);
                boolean enabled = requested.enabled(feature);
                if (rule.get() != enabled) rule.set(enabled, player.server);
            } else if (feature == Feature.ANTI_RAGE) {
                AntiRageSettings.update(player, requested.enabled(feature));
            }
        }
    }

    public static boolean keepsAmmo(Level level, ItemStack ammo) {
        if (ammo.isEmpty() || !enabled(level, Feature.AMMO_SAVER)) return false;
        Integer mappedThreshold = ammo.getItemHolder().getData(ModDataMaps.AMMO_SAVER_THRESHOLD);
        if (mappedThreshold != null) return ammo.getCount() >= mappedThreshold;
        int threshold = CommonConfig.AMMO_SAVER_STACK_SIZE.get();
        if (threshold == 0) {
            threshold = ammo.getMaxStackSize() > 64 ? 100 : 64;
        }
        return ammo.getCount() >= threshold;
    }

    public boolean update(Values updated) {
        if (!updated.valid()) return false;
        for (Feature feature : Feature.values()) {
            if (feature.delegated()) updated = updated.with(feature, false);
        }
        if (!values.equals(updated)) {
            values = updated;
            setDirty();
        }
        return true;
    }

    static WorldOptions load(CompoundTag tag, HolderLookup.Provider provider) {
        var options = new WorldOptions();
        int flags = 0;
        for (Feature feature : Feature.values()) {
            if (feature.delegated()) continue;
            boolean enabled = tag.contains(feature.key()) ? tag.getBoolean(feature.key()) : Values.DEFAULT.enabled(feature);
            if (enabled) flags |= 1 << feature.ordinal();
        }
        var storedLimits = tag.getCompound("item_stack_limits");
        var overrides = new HashMap<ResourceLocation, Integer>();
        for (String key : storedLimits.getAllKeys()) {
            var id = ResourceLocation.tryParse(key);
            int count = storedLimits.getInt(key);
            if (id != null && count > 0 && count <= ExpandedStacking.MAX_COUNT) overrides.put(id, count);
        }
        var limits = new ExpandedStacking.Limits(tag.getInt("bulk_stack_limit"), overrides);
        var savedProtections = new HashSet<ResourceLocation>();
        for (Tag entry : tag.getList("protected_mobs", Tag.TAG_STRING)) {
            var id = ResourceLocation.tryParse(entry.getAsString());
            if (id != null) savedProtections.add(id);
        }
        var mobs = new HashSet<>(savedProtections);
        mobs.retainAll(Values.SUPPORTED_PROTECTIONS);
        // 两种细分行为均已受保护时，才合并为一个开启的开关。
        var enderman = MobGriefingProtection.Rule.ENDERMAN.mob;
        if (savedProtections.contains(enderman.withSuffix("/take_block"))
            && savedProtections.contains(enderman.withSuffix("/place_block"))) mobs.add(enderman);
        var ghast = MobGriefingProtection.Rule.GHAST.mob;
        if (savedProtections.contains(ghast.withSuffix("/fireball_explosion"))
            && savedProtections.contains(ghast.withSuffix("/fireball_ignition"))) mobs.add(ghast);
        options.values = new Values(flags, limits.valid() ? limits : ExpandedStacking.Limits.DEFAULT, mobs);
        return options;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
        for (Feature feature : Feature.values()) {
            if (!feature.delegated()) tag.putBoolean(feature.key(), values.enabled(feature));
        }
        var storedLimits = new CompoundTag();
        values.stackLimits.overrides().forEach((id, count) -> storedLimits.putInt(id.toString(), count));
        tag.put("item_stack_limits", storedLimits);
        tag.putInt("bulk_stack_limit", values.stackLimits.bulkLimit());
        var mobs = new ListTag();
        values.protectedMobs.forEach(id -> mobs.add(StringTag.valueOf(id.toString())));
        tag.put("protected_mobs", mobs);
        return tag;
    }
}
