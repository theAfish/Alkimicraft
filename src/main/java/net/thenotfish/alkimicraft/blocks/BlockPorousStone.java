package net.thenotfish.alkimicraft.blocks;

import java.util.Optional;
import net.minecraft.block.*;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

public class BlockPorousStone extends FluidLoggedStone {
    public BlockPorousStone(Settings settings) {
        super(settings);
    }

    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (context instanceof EntityShapeContext) {
            EntityShapeContext entityShapeContext = (EntityShapeContext)context;
            Optional<Entity> optional = Optional.ofNullable(entityShapeContext.getEntity());
            if (optional.isPresent()) {
                Entity entity = (Entity)optional.get();

                if (!isPowder(entity)) {
                    return super.getCollisionShape(state, world, pos, context);
                }
            }
        }
        return VoxelShapes.empty();
    }

    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!(entity instanceof LivingEntity) || entity.getBlockStateAtPos().isOf(this)) {
            entity.slowMovement(state, new Vec3d(0.8999999761581421D, 0.9D, 0.9D));
        }
    }

    public static boolean isPowder(Entity entity){
        if (entity instanceof ItemEntity) {
            Item item = ((ItemEntity)entity).getStack().getItem();
            return item == Items.SUGAR || item == Items.REDSTONE || item == Items.IRON_NUGGET || item == Items.GOLD_NUGGET;
        }
        return false;
    }
}
