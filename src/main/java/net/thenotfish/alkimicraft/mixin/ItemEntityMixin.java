package net.thenotfish.alkimicraft.mixin;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.EntityInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.CreatureInBag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin extends Entity {

    @Shadow public abstract ItemStack getStack();

    public ItemEntityMixin(EntityType<?> entityType, World world) {
        super(entityType, world);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void spawnCoppoise(CallbackInfo ci){
        if (!isRemoved() && getWorld() instanceof ServerWorld world && getStack().isOf(ItemInit.COPPOISE_IN_BAG) && isOnGround()) {
            CreatureInBag.spawnEntity(world, EntityInit.COPPOISE, getStack(), getBlockPos());
            if (getStack().isEmpty()) discard();
        }
    }
}
