package net.thenotfish.alkimicraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.util.math.BlockPointer;
import net.thenotfish.alkimicraft.AlkimiCraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Apply the same open-water rule to the vanilla bottle dispenser. Honey is unaffected. */
@Mixin(targets = "net.minecraft.block.dispenser.DispenserBehavior$6")
public abstract class BottleDispenserMixin {
    @ModifyExpressionValue(method = "dispenseSilently", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/fluid/FluidState;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"))
    private boolean alkimicraft$drawFromStorage(boolean water, BlockPointer pointer) {
        return water && pointer.world().getRegistryKey() != AlkimiCraft.WORLD_KEY;
    }
}
