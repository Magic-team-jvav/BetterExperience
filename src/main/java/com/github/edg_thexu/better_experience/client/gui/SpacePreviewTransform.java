package com.github.edg_thexu.better_experience.client.gui;

import org.joml.Matrix4f;

public final class SpacePreviewTransform {
    private SpacePreviewTransform() {
    }

    public static Matrix4f model(int x, int y, int size) {
        float scale = size * 0.52F;
        // 沿用原版界面物品的坐标方向，GUI 投影已经翻转 Y 轴。
        return new Matrix4f().translate(x + size / 2F, y + size / 2F, 200)
            .scale(scale, -scale, scale)
            .rotateX((float) Math.toRadians(25)).rotateY((float) Math.toRadians(40))
            .translate(-0.5F, -0.5F, -0.5F);
    }
}
