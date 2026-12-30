package net.thenotfish.alkimicraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.item.GlassBottleItem;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(GlassBottleItem.class)
public abstract class GlassBottleItemMixin {
    // Vanilla takes unlimited clean bottles from anything tagged water, even sewage.
    // Barrel, cistern, flask and cauldron exchanges already account for each bottle.
    @ModifyExpressionValue(method = "use", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/fluid/FluidState;isIn(Lnet/minecraft/registry/tag/TagKey;)Z"))
    private boolean alkimicraft$drawFromStorage(boolean water, World world) {
        return water && world.getRegistryKey() != AlkimiCraft.WORLD_KEY;
    }
}
