package net.thenotfish.alkimicraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.Fluid;
import net.minecraft.item.BucketItem;
import net.thenotfish.alkimicraft.blocks.BlockProperties;
import net.thenotfish.alkimicraft.blocks.LoggableFluidsEnum;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BucketItem.class)
public abstract class BucketItemMixin {
    @Shadow @Final private Fluid fluid;

    // Extend only vanilla's waterlogging check. Keep its permission, sound and inventory handling.
    @ModifyExpressionValue(method = {"use", "placeFluid"}, at = @At(value = "FIELD",
            target = "Lnet/minecraft/fluid/Fluids;WATER:Lnet/minecraft/fluid/FlowableFluid;"))
    private FlowableFluid allowLoggedFluid(FlowableFluid water, @Local BlockState state) {
        if (state.contains(BlockProperties.fluidLogged) && fluid instanceof FlowableFluid flowable
                && LoggableFluidsEnum.getByFluid(fluid, 8).canFillWith(state)) {
            return flowable;
        }
        return water;
    }
}
