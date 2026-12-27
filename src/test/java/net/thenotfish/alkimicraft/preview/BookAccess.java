package net.thenotfish.alkimicraft.preview;

import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.client.gui.screen.recipebook.RecipeBookResults;
import net.minecraft.client.gui.widget.ToggleButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeBookWidget.class)
public interface BookAccess {
    @Accessor RecipeBookResults getRecipesArea();
    @Accessor ToggleButtonWidget getToggleCraftableButton();
    @Accessor TextFieldWidget getSearchField();
}
