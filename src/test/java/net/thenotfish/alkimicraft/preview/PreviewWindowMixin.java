package net.thenotfish.alkimicraft.preview;

import net.minecraft.client.util.Window;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keep the separate preview client off the player's desktop. Test source set only. */
@Mixin(Window.class)
abstract class PreviewWindowMixin {
    // A modal GLFW error dialog would stall unattended graphics tests indefinitely.
    @Inject(method = "throwGlError", at = @At("HEAD"))
    private static void reportGraphicsFailure(int error, long message, CallbackInfo ci) {
        if (Boolean.getBoolean("alkimicraft.hideTestWindow"))
            throw new IllegalStateException("GLFW " + error + " " + MemoryUtil.memUTF8(message));
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE",
            target = "Lorg/lwjgl/glfw/GLFW;glfwCreateWindow(IILjava/lang/CharSequence;JJ)J", remap = false))
    private void hidePreview(CallbackInfo ci) {
        if (Boolean.getBoolean("alkimicraft.ecologyPreview") || Boolean.getBoolean("alkimicraft.hideTestWindow")) {
            GLFW.glfwWindowHint(GLFW.GLFW_VISIBLE, GLFW.GLFW_FALSE);
            GLFW.glfwWindowHint(GLFW.GLFW_FOCUSED, GLFW.GLFW_FALSE);
            GLFW.glfwWindowHint(GLFW.GLFW_FOCUS_ON_SHOW, GLFW.GLFW_FALSE);
        }
    }
}
