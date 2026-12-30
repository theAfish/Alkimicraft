package net.thenotfish.alkimicraft.recipes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.*;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;

public record MixingRecipe(List<Ingredient> ingredients, int level, int duration, ItemStack result)
        implements Recipe<CraftingRecipeInput> {
    @Override
    public DefaultedList<Ingredient> getIngredients() {
        return DefaultedList.copyOf(Ingredient.EMPTY, ingredients.toArray(Ingredient[]::new));
    }

    @Override
    public boolean matches(CraftingRecipeInput input, World world) {
        if (input.getStackCount() != ingredients.size()) return false;
        RecipeMatcher matcher = new RecipeMatcher();
        for (int i = 0; i < input.getSize(); i++) {
            matcher.addInput(input.getStackInSlot(i), 1);
        }
        return matcher.match(this, null);
    }

    @Override
    public ItemStack craft(CraftingRecipeInput input, RegistryWrapper.WrapperLookup registries) {
        return result.copy();
    }

    @Override
    public boolean isIgnoredInRecipeBook() {
        return true;
    }

    @Override
    public boolean fits(int width, int height) {
        return width * height >= ingredients.size();
    }

    @Override
    public ItemStack getResult(RegistryWrapper.WrapperLookup registries) {
        return result;
    }

    @Override
    public RecipeType<?> getType() {
        return Type.INSTANCE;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MixingRecipeSerializer.INSTANCE;
    }

    public static final class Type implements RecipeType<MixingRecipe> {
        public static final Type INSTANCE = new Type();
        public static final String ID = "mixing_recipe";
        private Type() {}
    }

    public static final class MixingRecipeSerializer implements RecipeSerializer<MixingRecipe> {
        public static final MixingRecipeSerializer INSTANCE = new MixingRecipeSerializer();
        public static final Identifier ID = AlkimiCraft.id(Type.ID);
        private static final MapCodec<MixingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.DISALLOW_EMPTY_CODEC.listOf(1, 4).fieldOf("ingredients").forGetter(MixingRecipe::ingredients),
                Codec.intRange(1, 3).fieldOf("level").forGetter(MixingRecipe::level),
                Codec.intRange(1, 32767).optionalFieldOf("duration", 40).forGetter(MixingRecipe::duration),
                ItemStack.VALIDATED_CODEC.fieldOf("result").forGetter(MixingRecipe::result)
        ).apply(instance, MixingRecipe::new));
        private static final PacketCodec<RegistryByteBuf, MixingRecipe> PACKET_CODEC =
                PacketCodecs.registryCodec(CODEC.codec());

        @Override
        public MapCodec<MixingRecipe> codec() {
            return CODEC;
        }

        @Override
        public PacketCodec<RegistryByteBuf, MixingRecipe> packetCodec() {
            return PACKET_CODEC;
        }
    }
}
