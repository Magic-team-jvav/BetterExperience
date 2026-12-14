package com.github.edg_thexu.better_experience.module.worldoptions;

import com.github.edg_thexu.better_experience.Better_experience;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Ghast;
import net.minecraft.world.entity.projectile.LargeFireball;
import net.minecraft.world.entity.projectile.WitherSkull;
import net.minecraftforge.event.entity.EntityMobGriefingEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.jetbrains.annotations.Nullable;

@EventBusSubscriber(modid = Better_experience.MODID)
public final class MobGriefingProtection {
    private MobGriefingProtection() {
    }

    public enum Rule {
        CREEPER("creeper"),
        ENDERMAN("enderman"),
        WITHER("wither"),
        GHAST("ghast");

        public final String key;
        public final ResourceLocation mob;

        Rule(String key) {
            this.key = key;
            this.mob = ResourceLocation.withDefaultNamespace(key);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void protectBlocks(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        if (!(entity.level() instanceof ServerLevel level)) return;

        Rule rule = protectionFor(entity);
        if (rule != null && WorldOptions.get(level.getServer()).values().protectedMobs().contains(rule.mob)) {
            event.setResult(Event.Result.DENY);
        }
    }

    private static @Nullable Rule protectionFor(Entity entity) {
        if (entity instanceof Creeper) return Rule.CREEPER;
        if (entity instanceof EnderMan) return Rule.ENDERMAN;
        if (entity instanceof WitherBoss || entity instanceof WitherSkull) return Rule.WITHER;
        // 火球分别检查施放者能否引燃，以及火球能否炸坏方块。
        if (entity instanceof Ghast || (entity instanceof LargeFireball fireball && fireball.getOwner() instanceof Ghast)) {
            return Rule.GHAST;
        }
        return null;
    }
}
