package net.thenotfish.alkimicraft.mixin;

import net.minecraft.client.gui.screen.recipebook.RecipeBookWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeBookWidget.class)
public interface WorkshopSearchAccess {
    @Accessor("searchField") TextFieldWidget alkimicraft$searchField();
    @Accessor("narrow") boolean alkimicraft$narrow();
}
