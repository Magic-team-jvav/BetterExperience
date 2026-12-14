package com.github.edg_thexu.better_experience.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FriendlyByteBuf.class)
public abstract class StackNetworkMixin {
    // 常规数量保留原版格式，大堆叠使用负数标记和变长整数。安装汇流前置时由其处理。
    @WrapOperation(method = "writeItemStack", remap = false, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/network/FriendlyByteBuf;writeByte(I)Lio/netty/buffer/ByteBuf;"))
    private ByteBuf writeCount(FriendlyByteBuf buf, int count, Operation<ByteBuf> original) {
        if (count <= Byte.MAX_VALUE) return original.call(buf, count);
        buf.writeByte(Byte.MIN_VALUE);
        return buf.writeVarInt(count);
    }

    @ModifyVariable(method = "readItem", at = @At("STORE"), ordinal = 0)
    private int readCount(int count) {
        if (count != Byte.MIN_VALUE) return count;
        int extended = ((FriendlyByteBuf) (Object) this).readVarInt();
        if (extended <= Byte.MAX_VALUE) throw new IllegalArgumentException("Invalid stack count");
        return extended;
    }
}
