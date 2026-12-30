package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.entities.WindVaneEntity;
import net.thenotfish.alkimicraft.weather.AshWind;

public final class WindVane extends BlockWithEntity {
    private static final MapCodec<WindVane> CODEC = createCodec(WindVane::new);
    private static final VoxelShape SHAPE = VoxelShapes.union(createCuboidShape(5, 0, 5, 11, 11, 11),
            createCuboidShape(2, 10, 2, 14, 16, 14));

    public WindVane() { this(BranchSpan.wood().noCollision()); }
    private WindVane(Settings settings) { super(settings); }
    @Override protected MapCodec<WindVane> getCodec() { return CODEC; }
    @Override protected BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new WindVaneEntity(pos, state);
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }
    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var base = pos.down();
        var block = world.getBlockState(base);
        return world.getFluidState(pos).isEmpty() && (block.getBlock() instanceof BranchPost
                || block.getBlock() instanceof BranchSpan || block.isSideSolidFullSquare(world, base, Direction.UP));
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }
    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                          BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        if (!world.isClient) {
            var wind = AshWind.forecast(world.getTime());
            int percent = Math.round(AshWind.strength(world, pos, wind) * 100);
            var result = world.getRegistryKey() != AlkimiCraft.WORLD_KEY ? Text.translatable("wind.alkimicraft.dimension")
                    : percent == 0 ? Text.translatable("wind.alkimicraft.calm")
                    : Text.translatable("wind.alkimicraft.vane", wind.direction(), wind.bearing(), percent);
            player.sendMessage(result, true);
        }
        return ActionResult.success(world.isClient);
    }
}
