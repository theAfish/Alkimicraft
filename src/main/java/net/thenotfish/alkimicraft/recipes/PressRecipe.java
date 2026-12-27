package net.thenotfish.alkimicraft.recipes;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.recipe.*;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.util.Identifier;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.RecipeInit;

public record PressRecipe(Ingredient input, ItemStack residue, Identifier liquid, int units)
        implements Recipe<SingleStackRecipeInput> {
    public static final RecipeSerializer<PressRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<PressRecipe> codec = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.DISALLOW_EMPTY_CODEC.fieldOf("input").forGetter(PressRecipe::input),
                ItemStack.VALIDATED_CODEC.fieldOf("residue").forGetter(PressRecipe::residue),
                Identifier.CODEC.fieldOf("liquid").forGetter(PressRecipe::liquid),
                Codec.intRange(1, 16).fieldOf("units").forGetter(PressRecipe::units)
        ).apply(i, PressRecipe::new));
        private final PacketCodec<RegistryByteBuf, PressRecipe> packetCodec = PacketCodecs.registryCodec(codec.codec());

        @Override public MapCodec<PressRecipe> codec() { return codec; }
        @Override public PacketCodec<RegistryByteBuf, PressRecipe> packetCodec() { return packetCodec; }
    };

    @Override public boolean matches(SingleStackRecipeInput in, World world) { return input.test(in.item()); }
    @Override public ItemStack craft(SingleStackRecipeInput in, RegistryWrapper.WrapperLookup lookup) { return residue.copy(); }
    @Override public boolean fits(int width, int height) { return width * height > 0; }
    @Override public boolean isIgnoredInRecipeBook() { return true; }
    @Override public ItemStack getResult(RegistryWrapper.WrapperLookup lookup) { return residue; }
    @Override public RecipeType<?> getType() { return RecipeInit.PRESS; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER; }
}
