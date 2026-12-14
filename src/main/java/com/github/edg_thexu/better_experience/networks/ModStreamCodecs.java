package com.github.edg_thexu.better_experience.networks;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.mesdag.portlib.network.PortRegistryFriendlyByteBuf;
import org.mesdag.portlib.network.codec.PortByteBufCodecs;
import org.mesdag.portlib.network.codec.PortStreamCodec;

// 独立实现方块状态编解码，注册网络包时无需 MagicLib。
public final class ModStreamCodecs {

    public static final PortStreamCodec<PortRegistryFriendlyByteBuf, BlockState> BLOCK_STATE = new PortStreamCodec<>() {
        private final PortStreamCodec<PortRegistryFriendlyByteBuf, Block> blockCodec = PortByteBufCodecs.registry(Registries.BLOCK);

        @Override
        public BlockState decode(PortRegistryFriendlyByteBuf buffer) {
            Block block = blockCodec.decode(buffer);
            return block.getStateDefinition().getPossibleStates().get(buffer.readVarInt());
        }

        @Override
        public void encode(PortRegistryFriendlyByteBuf buffer, BlockState value) {
            Block block = value.getBlock();
            blockCodec.encode(buffer, block);
            buffer.writeVarInt(block.getStateDefinition().getPossibleStates().indexOf(value));
        }
    };

    private ModStreamCodecs() {
    }
}
