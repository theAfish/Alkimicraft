package net.thenotfish.alkimicraft.preview;

import java.util.List;
import net.minecraft.client.gui.screen.recipebook.RecipeBookResults;
import net.minecraft.client.gui.screen.recipebook.AnimatedResultButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RecipeBookResults.class)
public interface ResultsAccess {
    @Accessor List<AnimatedResultButton> getResultButtons();
}
