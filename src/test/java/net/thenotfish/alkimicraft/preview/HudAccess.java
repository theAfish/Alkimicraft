package net.thenotfish.alkimicraft.preview;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The survival trial observes the actual action bar, including packets sent while the HUD is hidden. */
@Mixin(InGameHud.class)
public interface HudAccess {
    @Accessor Text getOverlayMessage();
    @Accessor int getOverlayRemaining();
}
