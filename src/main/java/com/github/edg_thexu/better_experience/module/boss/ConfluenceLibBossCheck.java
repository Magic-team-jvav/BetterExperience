package com.github.edg_thexu.better_experience.module.boss;

import net.minecraft.world.entity.LivingEntity;
import org.confluence.lib.api.entity.Boss;

// 加载 MagicLib 时才使用其首领类型判定。
final class ConfluenceLibBossCheck {

    private ConfluenceLibBossCheck() {
    }

    static boolean isBoss(LivingEntity entity) {
        return entity instanceof Boss;
    }
}
