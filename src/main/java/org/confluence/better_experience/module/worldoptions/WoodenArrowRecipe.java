package org.confluence.better_experience.module.worldoptions;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.confluence.better_experience.Better_experience;

import java.util.function.Supplier;

public record WoodenArrowRecipe(int sticks, int arrows) implements Recipe<WoodenArrowRecipe.Input> {
    public static final ResourceLocation ID = Better_experience.space("wooden_arrow");
    public static final DeferredRegister<RecipeType<?>> TYPES =
        DeferredRegister.create(Registries.RECIPE_TYPE, Better_experience.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(Registries.RECIPE_SERIALIZER, Better_experience.MODID);
    private static final Supplier<RecipeType<WoodenArrowRecipe>> TYPE =
        TYPES.register("wooden_arrow", () -> RecipeType.simple(ID));
    private static final Supplier<RecipeSerializer<WoodenArrowRecipe>> SERIALIZER =
        SERIALIZERS.register("wooden_arrow", Serializer::new);

    public record Input(ItemStack feather, ItemStack sticks, ItemStack flint) implements RecipeInput {
        @Override
        public ItemStack getItem(int slot) {
            return switch (slot) {
                case 0 -> feather;
                case 1 -> sticks;
                case 2 -> flint;
                default -> throw new IndexOutOfBoundsException(slot);
            };
        }

        @Override
        public int size() {
            return 3;
        }
    }

    @Override
    public boolean matches(Input input, Level level) {
        return input.feather().is(Items.FEATHER) && input.sticks().is(Items.STICK)
            && input.sticks().getCount() >= sticks && input.flint().is(Items.FLINT);
    }

    @Override
    public ItemStack assemble(Input input, HolderLookup.Provider registries) {
        return getResultItem(registries);
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return new ItemStack(Items.ARROW, arrows);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 1;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return TYPE.get();
    }

    private static final class Serializer implements RecipeSerializer<WoodenArrowRecipe> {
        private static final MapCodec<WoodenArrowRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.intRange(1, 64).fieldOf("sticks").forGetter(WoodenArrowRecipe::sticks),
            Codec.intRange(1, 64).fieldOf("arrows").forGetter(WoodenArrowRecipe::arrows)
        ).apply(instance, WoodenArrowRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, WoodenArrowRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, WoodenArrowRecipe::sticks,
            ByteBufCodecs.VAR_INT, WoodenArrowRecipe::arrows,
            WoodenArrowRecipe::new);

        @Override
        public MapCodec<WoodenArrowRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, WoodenArrowRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
