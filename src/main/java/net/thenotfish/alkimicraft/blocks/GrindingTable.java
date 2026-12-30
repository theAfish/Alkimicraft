package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.blocks.entities.GrindingTableEntity;

public final class GrindingTable extends BlockWithEntity {
    public static final IntProperty PHASE = IntProperty.of("phase", 0, 3);
    private static final MapCodec<GrindingTable> CODEC = createCodec(GrindingTable::new);
    private static final VoxelShape BODY = VoxelShapes.union(createCuboidShape(1, 0, 2, 15, 8, 14),
            createCuboidShape(2, 8, 2, 14, 13, 14), createCuboidShape(4, 5, 0, 12, 8, 3));
    private static final VoxelShape[] SHAPES = {
            VoxelShapes.union(BODY, createCuboidShape(11, 13, 7, 13, 16, 9)),
            VoxelShapes.union(BODY, createCuboidShape(7, 13, 11, 9, 16, 13)),
            VoxelShapes.union(BODY, createCuboidShape(3, 13, 7, 5, 16, 9)),
            VoxelShapes.union(BODY, createCuboidShape(7, 13, 3, 9, 16, 5))};

    public GrindingTable() { this(Settings.create().strength(1.7f).nonOpaque().sounds(BlockSoundGroup.STONE)); }
    private GrindingTable(Settings settings) { super(settings); }
    @Override protected MapCodec<GrindingTable> getCodec() { return CODEC; }
    @Override protected BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(PHASE); }
    @Override public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new GrindingTableEntity(pos, state);
    }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView w, BlockPos p, ShapeContext ctx) {
        return SHAPES[state.get(PHASE)];
    }
    @Override protected VoxelShape getCollisionShape(BlockState state, BlockView w, BlockPos p, ShapeContext ctx) {
        return BODY;
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                                       PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ItemActionResult.FAIL;
        if (Grinding.forTable(stack) == null && (!stack.isEmpty() || !player.getOffHandStack().isEmpty()))
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world instanceof ServerWorld server && world.getBlockEntity(pos) instanceof GrindingTableEntity table) {
            // The projecting tray's top is level with the tabletop. Clicking it should still collect.
            boolean top = hit.getPos().y - pos.getY() >= .5 && hit.getPos().z - pos.getZ() >= 2 / 16d;
            table.use(server, player, stack, top);
        }
        return ItemActionResult.success(world.isClient);
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld w, BlockPos p, Random random) {
        if (state.get(PHASE) != 0 && w.getBlockEntity(p) instanceof GrindingTableEntity table) table.turn(w);
    }

    @Override protected void onStateReplaced(BlockState state, World w, BlockPos p, BlockState next, boolean moved) {
        if (!state.isOf(next.getBlock()) && !w.isClient && w.getBlockEntity(p) instanceof GrindingTableEntity table)
            ItemScatterer.spawn(w, p, table);
        super.onStateReplaced(state, w, p, next, moved);
    }
}
