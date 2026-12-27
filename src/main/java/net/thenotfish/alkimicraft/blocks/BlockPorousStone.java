package net.thenotfish.alkimicraft.blocks;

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

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        if (context instanceof EntityShapeContext shape) {
            var entity = shape.getEntity();
            if (entity != null && !isPowder(entity)) return super.getCollisionShape(state, world, pos, context);
        }
        return VoxelShapes.empty();
    }

    @Override
    public void onEntityCollision(BlockState state, World world, BlockPos pos, Entity entity) {
        if (!(entity instanceof LivingEntity) || entity.getBlockStateAtPos().isOf(this)) {
            entity.slowMovement(state, new Vec3d(0.8999999761581421D, 0.9D, 0.9D));
        }
    }

    public static boolean isPowder(Entity entity) {
        if (!(entity instanceof ItemEntity drop)) return false;
        Item item = drop.getStack().getItem();
        return item == Items.SUGAR || item == Items.REDSTONE || item == Items.IRON_NUGGET || item == Items.GOLD_NUGGET;
    }
}
