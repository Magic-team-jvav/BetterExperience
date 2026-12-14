package com.github.edg_thexu.better_experience.module.worldoptions;

import com.github.edg_thexu.better_experience.Better_experience;
import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Supplier;

public record WoodenArrowRecipe(ResourceLocation getId, int sticks, int arrows) implements Recipe<Container> {
    public static final ResourceLocation ID = Better_experience.space("wooden_arrow");
    public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Better_experience.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Better_experience.MODID);
    private static final Supplier<RecipeType<WoodenArrowRecipe>> TYPE = TYPES.register("wooden_arrow", () -> RecipeType.simple(ID));
    private static final Supplier<RecipeSerializer<WoodenArrowRecipe>> SERIALIZER = SERIALIZERS.register("wooden_arrow", Serializer::new);

    @Override
    public boolean matches(Container input, Level level) {
        return input.getItem(0).is(Items.FEATHER) && input.getItem(1).is(Items.STICK)
            && input.getItem(1).getCount() >= sticks && input.getItem(2).is(Items.FLINT);
    }

    @Override
    public ItemStack assemble(Container input, RegistryAccess registries) {
        return getResultItem(registries);
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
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

    public WoodenArrowRecipe {
        if (sticks < 1 || sticks > 64 || arrows < 1 || arrows > 64)
            throw new IllegalArgumentException("Invalid arrow recipe");
    }

    private static final class Serializer implements RecipeSerializer<WoodenArrowRecipe> {
        public WoodenArrowRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new WoodenArrowRecipe(id, json.get("sticks").getAsInt(), json.get("arrows").getAsInt());
        }

        public WoodenArrowRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new WoodenArrowRecipe(id, buf.readVarInt(), buf.readVarInt());
        }

        public void toNetwork(FriendlyByteBuf buf, WoodenArrowRecipe recipe) {
            buf.writeVarInt(recipe.sticks());
            buf.writeVarInt(recipe.arrows());
        }
    }
}
