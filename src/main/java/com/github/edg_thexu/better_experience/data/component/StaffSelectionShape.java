package com.github.edg_thexu.better_experience.data.component;

import com.github.edg_thexu.better_experience.module.boomstaff.StaffSelectionBounds;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

// 用第一点到第二点的有向偏移保存形状，避免记录世界坐标。
public record StaffSelectionShape(BlockPos offset) {
    public static final Codec<StaffSelectionShape> CODEC = BlockPos.CODEC.xmap(StaffSelectionShape::new, StaffSelectionShape::offset);
    public static final PortStreamCodec<FriendlyByteBuf, StaffSelectionShape> STREAM_CODEC = PortByteBufCodecs.BLOCK_POS.map(StaffSelectionShape::new, StaffSelectionShape::offset);

    public StaffSelectionShape {
        offset = offset.immutable();
    }

    public static StaffSelectionShape fromCorners(BlockPos pos1, BlockPos pos2) {
        return new StaffSelectionShape(pos2.subtract(pos1));
    }

    public StaffSelectionBounds at(BlockPos pos1) {
        return StaffSelectionBounds.of(pos1, pos1.offset(offset));
    }

    // 将几何中心对齐到该形状最近的方块放置位置。
    public StaffSelectionBounds centeredAt(Vec3 center) {
        int x = Math.abs(offset.getX());
        int y = Math.abs(offset.getY());
        int z = Math.abs(offset.getZ());
        BlockPos min = BlockPos.containing(center.add(-x / 2.0, -y / 2.0, -z / 2.0));
        return StaffSelectionBounds.of(min, min.offset(x, y, z));
    }

    public boolean fits(int maxSide) {
        return at(BlockPos.ZERO).fits(maxSide);
    }
}
