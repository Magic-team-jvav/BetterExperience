package com.github.edg_thexu.better_experience.module.boomstaff;

import net.minecraft.world.phys.Vec3;

// 选区中心保持在视线距离范围内，到达任一边界后仍跟随视角。
public final class StaffAimCursor {
    private double distance = Double.NaN;
    private double lastValidDistance = Double.NaN;
    private Vec3 lastValidPoint;

    public void reset() {
        distance = Double.NaN;
        lastValidDistance = Double.NaN;
        lastValidPoint = null;
    }

    public Vec3 update(StaffAimRange range, Vec3 eye, Vec3 look, double initialDistance) {
        if (Double.isNaN(distance)) distance = initialDistance;
        // 玩家走动后，固定的世界坐标可能超出可达范围。
        // 恢复有效的视线距离，避免提交超距的爆炸中心。
        if (!range.contains(distance) && lastValidPoint != null
            && !range.withinMaximumReach(eye, lastValidPoint, 0)) {
            distance = net.minecraft.util.Mth.clamp(lastValidDistance, range.min(), range.max());
        }
        if (range.contains(distance)) {
            lastValidDistance = distance;
            lastValidPoint = range.position(eye, look, distance);
        }
        return lastValidPoint;
    }

    public void move(StaffAimRange range, double delta) {
        // 被拒绝的输入不累计越界距离。
        double base = Double.isNaN(lastValidDistance) ? distance : lastValidDistance;
        // 准星命中新方块时，可用距离范围可能移动到上次距离之外。
        // 之后朝有效范围滚动时应立即生效。
        if (!range.contains(base) && ((distance < range.min() && delta > 0)
            || (distance > range.max() && delta < 0))) base = distance;
        if (!Double.isNaN(base)) {
            double next = base + delta;
            // 越过任一边界时拒绝本次滚动，保留已接受的距离。
            // 距离达到上下限时，中心仍随视角移动。
            distance = range.contains(base) && !range.contains(next) ? base : next;
        }
    }
}
