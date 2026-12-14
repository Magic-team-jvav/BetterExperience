package com.github.edg_thexu.better_experience.module.boomstaff;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

// 锁定形状的几何中心使用独立距离范围，不受形状大小影响。
public record StaffAimRange(double min, double max) {
    public static StaffAimRange of(double blockDistance, double maxReach) {
        double lower = Double.isFinite(blockDistance) ? blockDistance : 1;
        return new StaffAimRange(net.minecraft.util.Mth.clamp(lower, 0, maxReach), maxReach);
    }

    public boolean contains(double distance) {
        return Double.isFinite(distance) && distance >= min && distance <= max;
    }

    // 这里只限制最大距离，最近预览距离由客户端瞄准逻辑处理。
    public boolean withinMaximumReach(Vec3 eye, Vec3 center, double tolerance) {
        double squaredDistance = eye.distanceToSqr(center);
        double reach = max + tolerance;
        return Double.isFinite(squaredDistance) && squaredDistance <= reach * reach + 1.0E-6;
    }

    public BlockPos point(Vec3 eye, Vec3 look, double distance) {
        return BlockPos.containing(position(eye, look, distance));
    }

    public Vec3 position(Vec3 eye, Vec3 look, double distance) {
        return eye.add(look.scale(distance));
    }
}
