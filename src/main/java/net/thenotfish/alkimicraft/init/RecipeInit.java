package net.thenotfish.alkimicraft.init;

import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.recipes.MixingRecipe;

public class RecipeInit {
    public static RecipeType<MixingRecipe> MIXING_RECIPE = Registry.register(Registries.RECIPE_TYPE, Identifier.of(AlkimiCraft.MOD_ID, MixingRecipe.Type.ID), MixingRecipe.Type.INSTANCE);

    public static void init(){
        Registry.register(Registries.RECIPE_SERIALIZER, MixingRecipe.MixingRecipeSerializer.ID,
                MixingRecipe.MixingRecipeSerializer.INSTANCE);
    }
}
