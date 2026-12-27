package net.thenotfish.alkimicraft.init;

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.advancement.criterion.InventoryChangedCriterion;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.recipe.RecipeType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.recipes.MixingRecipe;
import net.thenotfish.alkimicraft.recipes.PressRecipe;

public class RecipeInit {
    private static final Identifier PRESS_ID = AlkimiCraft.id("pressing");
    public static final RecipeType<PressRecipe> PRESS = Registry.register(Registries.RECIPE_TYPE,
            PRESS_ID, new RecipeType<PressRecipe>() {});
    public static RecipeType<MixingRecipe> MIXING_RECIPE = Registry.register(Registries.RECIPE_TYPE,
            AlkimiCraft.id(MixingRecipe.Type.ID), MixingRecipe.Type.INSTANCE);

    // A player upgrading with a stack already in inventory may never get a new
    // inventory_changed event for it. Replay only our simple material predicates
    // once on join, leaving vanilla and other mods' advancement listeners alone.
    public static void discoverCarriedMaterials(ServerPlayerEntity player) {
        var tracker = player.getAdvancementTracker();
        var inventory = player.getInventory();
        for (var entry : player.getServerWorld().getServer().getAdvancementLoader().getAdvancements()) {
            if (!entry.id().getNamespace().equals(AlkimiCraft.MOD_ID) || !entry.id().getPath().startsWith("recipes/")
                    || entry.value().rewards().recipes().isEmpty() || tracker.getProgress(entry).isDone()) continue;
            for (var criterion : entry.value().criteria().entrySet()) {
                if (!(criterion.getValue().conditions() instanceof InventoryChangedCriterion.Conditions test)
                        || test.player().isPresent() || !test.slots().equals(InventoryChangedCriterion.Conditions.Slots.ANY)
                        || test.items().size() != 1) continue;
                if (inventory.contains(test.items().getFirst()::test)) {
                    tracker.grantCriterion(entry, criterion.getKey());
                    if (tracker.getProgress(entry).isDone()) break;
                }
            }
        }
    }

    public static void init() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> discoverCarriedMaterials(handler.player));
        Registry.register(Registries.RECIPE_SERIALIZER, PRESS_ID, PressRecipe.SERIALIZER);
        Registry.register(Registries.RECIPE_SERIALIZER, MixingRecipe.MixingRecipeSerializer.ID,
                MixingRecipe.MixingRecipeSerializer.INSTANCE);
    }
}
