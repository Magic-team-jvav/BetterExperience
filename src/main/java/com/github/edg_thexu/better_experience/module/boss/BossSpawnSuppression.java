package com.github.edg_thexu.better_experience.module.boss;

import com.github.edg_thexu.better_experience.Better_experience;
import com.github.edg_thexu.better_experience.config.CommonConfig;
import com.github.edg_thexu.better_experience.intergration.confluence_lib.ConfluenceLibHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import java.util.*;

@EventBusSubscriber(modid = Better_experience.MODID)
public final class BossSpawnSuppression {
    public static final double RADIUS = 192.0;

    private static final Map<ServerLevel, Set<UUID>> bosses = new WeakHashMap<>();

    @SubscribeEvent
    public static void onLeave(EntityLeaveLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        var tracked = bosses.get(level);
        if (tracked != null) tracked.remove(event.getEntity().getUUID());
    }

    private BossSpawnSuppression() {
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) return;
        if (event.getEntity() instanceof LivingEntity living && isBoss(living)) {
            bosses.computeIfAbsent(level, ignored -> new HashSet<>()).add(living.getUUID());
            return;
        }
        if (event.loadedFromDisk()
            || !CommonConfig.NO_NATURAL_MONSTERS_DURING_BOSS.get()
            || !(event.getEntity() instanceof Mob mob)
            || !isSuppressedSpawnType(mob.getSpawnType())
            || !(mob instanceof Enemy || mob.getType().getCategory() == MobCategory.MONSTER)
            || isBoss(mob)) {
            return;
        }

        // 实体加入世界时，所在区块可能尚未达到 FULL 状态。
        // 只遍历已加载的实体，避免在此事件中触发区块加载。
        // 此处还能拦截绕过 PositionCheck 的汇流刷怪逻辑。
        for (UUID id : bosses.getOrDefault(level, Set.of())) {
            Entity entity = level.getEntity(id);
            if (entity instanceof LivingEntity boss && boss.isAlive() && isBoss(boss)
                && boss.distanceToSqr(mob) <= RADIUS * RADIUS) {
                event.setCanceled(true);
                return;
            }
        }
    }

    static boolean isSuppressedSpawnType(MobSpawnType type) {
        return type == MobSpawnType.NATURAL || type == MobSpawnType.CHUNK_GENERATION;
    }

    static boolean isBoss(LivingEntity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES)
            || ConfluenceLibHelper.isLoaded() && ConfluenceLibBossCheck.isBoss(entity);
    }
}
