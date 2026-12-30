package net.thenotfish.alkimicraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PlantBlock;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.FlowableFluid;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BucketItem;
import net.minecraft.item.EntityBucketItem;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.BlockProperties;
import net.thenotfish.alkimicraft.blocks.LoggableFluidsEnum;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BucketItem.class)
public abstract class BucketItemMixin {
    @Shadow @Final private Fluid fluid;
    @Shadow protected abstract void playEmptyingSound(PlayerEntity player, WorldAccess world, BlockPos pos);

    @Unique
    private static boolean alkimicraft$groundCover(BlockState state) {
        return state.isOf(BlockInit.LOOSE_ASH) || state.getBlock() instanceof PlantBlock && state.getFluidState().isEmpty();
    }

    // Wooden buckets and dispensers reach the same placement hook.
    @Inject(method = "placeFluid", at = @At("HEAD"), cancellable = true)
    private void soakSoil(PlayerEntity player, World world, BlockPos pos, BlockHitResult hit,
                          CallbackInfoReturnable<Boolean> result) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || (Object)this instanceof EntityBucketItem
                || fluid != Fluids.WATER && fluid != FluidInit.TOXIC_SEWAGE_STILL
                || world.isOutOfHeightLimit(pos)) return;
        var target = world.getBlockState(pos);
        if (target.isOf(BlockInit.STANDING_WATER) || world.getBlockState(pos.down()).isOf(BlockInit.STANDING_WATER)) {
            result.setReturnValue(false);
            return;
        }
        boolean flow = (target.isOf(Blocks.WATER) || target.isOf(BlockInit.TOXIC_SEWAGE))
                && !target.getFluidState().isStill();
        if (!target.isAir() && !alkimicraft$groundCover(target) && !flow) return;
        // A crop or a thin layer of loose ash must not hide the bed under it.
        var ground = pos.down();
        var soil = ground;
        if (hit != null && alkimicraft$groundCover(world.getBlockState(hit.getBlockPos()))) soil = hit.getBlockPos().down();
        else if (alkimicraft$groundCover(world.getBlockState(ground))) soil = ground.down();
        if (player != null && !world.canPlayerModifyAt(player, soil)) {
            result.setReturnValue(false);
            return;
        }
        var pour = SoilMoisture.pour(world, soil, fluid == FluidInit.TOXIC_SEWAGE_STILL);
        if (pour == SoilMoisture.Pour.PASS) return;
        if (pour == SoilMoisture.Pour.PLACED) playEmptyingSound(player, world, pos);
        result.setReturnValue(pour == SoilMoisture.Pour.PLACED);
    }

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
