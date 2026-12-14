package com.github.edg_thexu.better_experience.mixin;

import com.github.edg_thexu.better_experience.module.worldoptions.ExpandedStacking;
import net.minecraft.world.Container;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

@Mixin(value = Container.class, priority = 900)
public interface ContainerStackLimitMixin {
    /**
     * @author Better Experience
     * @reason Forge 1.20.1 的接口默认方法无法使用注入器，安装汇流时由汇流处理容器上限。
     */
    @Overwrite
    default int getMaxStackSize() {
        return ExpandedStacking.enabled() ? ExpandedStacking.MAX_COUNT : 64;
    }
}
