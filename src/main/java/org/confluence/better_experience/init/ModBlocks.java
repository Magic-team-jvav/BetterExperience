package org.confluence.better_experience.init;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.better_experience.Better_experience;
import org.confluence.better_experience.block.AutoFishBlock;
import org.confluence.better_experience.block.AutoSellBlock;
import org.confluence.better_experience.block.BossExchangeBlock;
import org.confluence.better_experience.intergration.OptionalMod;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;
import java.util.function.Supplier;


public class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Better_experience.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(BuiltInRegistries.BLOCK_ENTITY_TYPE, Better_experience.MODID);

    public static final DeferredBlock<AutoFishBlock> AUTO_FISH_BLOCK = registerSingleBlock("auto_fish_block", () -> new AutoFishBlock(Block.Properties.ofFullCopy(Blocks.GOLD_BLOCK).lightLevel(state -> state.getValue(AutoFishBlock.TURN) ? 10 : 0)));
    public static final Supplier<BlockEntityType<AutoFishBlock.AutoFishMachineEntity>> AUTO_FISH_BLOCK_ENTITY = registerBlockEntity("auto_fish_block_entity", () -> BlockEntityType.Builder.of(AutoFishBlock.AutoFishMachineEntity::new, AUTO_FISH_BLOCK.get()).build(null));
    public static final DeferredItem<BlockItem> AUTO_FISH_BLOCK_ITEM = ModItems.ITEMS.register("auto_fish_block", () -> new AutoFishBlock.Item(AUTO_FISH_BLOCK.get()));

    // 以下是加载confluence以后才会注册
    public static final DeferredBlock<AutoSellBlock> AUTO_SELL_BLOCK = registerDecoration("auto_sell_block", () -> new AutoSellBlock(Block.Properties.ofFullCopy(Blocks.STONE).noOcclusion()), ModBlocks::registerWithItem, OptionalMod.CONFLUENCE::isLoaded);
    public static final Supplier<BlockEntityType<AutoSellBlock.AutoSellBlockEntity>> AUTO_SELL_BLOCK_ENTITY = registerBlockEntityDecoration("auto_sell_block_entity", () -> BlockEntityType.Builder.of(AutoSellBlock.AutoSellBlockEntity::new, AUTO_SELL_BLOCK.get()).build(null), ModBlocks::registerBlockEntity, OptionalMod.CONFLUENCE::isLoaded);
    public static final @Nullable DeferredBlock<BossExchangeBlock> BOSS_EXCHANGE = registerDecoration("boss_exchange",
        () -> new BossExchangeBlock(Block.Properties.ofFullCopy(Blocks.CHISELED_STONE_BRICKS), false),
        ModBlocks::registerWithItem, OptionalMod.CONFLUENCE::isLoaded);
    public static final @Nullable DeferredBlock<BossExchangeBlock> BOSS_BAG_SHOP = registerDecoration("boss_bag_shop",
        () -> new BossExchangeBlock(Block.Properties.ofFullCopy(Blocks.POLISHED_BLACKSTONE_BRICKS), true),
        ModBlocks::registerWithItem, OptionalMod.CONFLUENCE::isLoaded);


    private static <B extends Block> DeferredBlock<B> registerWithItem(String id, Supplier<B> block) {
        DeferredBlock<B> object = BLOCKS.register(id, block);
        ModItems.ITEMS.registerSimpleBlockItem(object);
        return object;
    }


    private static <B extends Block> DeferredBlock<B> registerSingleBlock(String id, Supplier<B> block) {
        DeferredBlock<B> object = BLOCKS.register(id, block);
        return object;
    }

    public static <B extends BlockEntityType<?>> DeferredHolder<BlockEntityType<?>, B> registerBlockEntity(String id, Supplier<? extends B> blockEntity) {
        return BLOCK_ENTITIES.register(id, blockEntity);
    }

    private static <B extends Block> DeferredBlock<B> registerDecoration(String id, Supplier<B> block, BiFunction<String, Supplier<B>, DeferredBlock<B>> register, Supplier<Boolean> condition) {
        if (condition.get()) {
            return register.apply(id, block);
        }
        return null;
    }

    public static <B extends BlockEntityType<?>> DeferredHolder<BlockEntityType<?>, B> registerBlockEntityDecoration(
        String id,
        Supplier<? extends B> blockEntity,
        BiFunction<String, Supplier<? extends B>, DeferredHolder<BlockEntityType<?>, B>> register,
        Supplier<Boolean> condition) {
        if (condition.get()) {
            return register.apply(id, blockEntity);
        }
        return null;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        BLOCK_ENTITIES.register(bus);
    }

}
