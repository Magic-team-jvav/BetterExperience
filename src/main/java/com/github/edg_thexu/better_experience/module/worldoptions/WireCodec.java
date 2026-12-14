package com.github.edg_thexu.better_experience.module.worldoptions;

import net.minecraft.network.FriendlyByteBuf;

import java.util.function.BiConsumer;
import java.util.function.Function;

public record WireCodec<T>(BiConsumer<FriendlyByteBuf, T> writer, Function<FriendlyByteBuf, T> reader) {
    public void encode(FriendlyByteBuf buf, T value) {
        writer.accept(buf, value);
    }

    public T decode(FriendlyByteBuf buf) {
        return reader.apply(buf);
    }
}
