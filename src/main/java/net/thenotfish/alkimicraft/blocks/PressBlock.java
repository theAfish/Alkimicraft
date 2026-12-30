package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.*;
import net.minecraft.util.*;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.blocks.entities.PressEntity;

public final class PressBlock extends BlockWithEntity {
    public static final IntProperty VESSEL = IntProperty.of("vessel", 0, 2);
    public static final IntProperty FILL = IntProperty.of("fill", 0, 3);
    public static final BooleanProperty LOADED = BooleanProperty.of("loaded");
    public static final BooleanProperty OUTPUT = BooleanProperty.of("output");
    private static final MapCodec<PressBlock> CODEC = createCodec(PressBlock::new);

    public PressBlock() { this(Settings.create().strength(2).sounds(BlockSoundGroup.WOOD).nonOpaque()); }
    private PressBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(LOADED, false).with(OUTPUT, false).with(VESSEL, 0).with(FILL, 0));
    }
    protected MapCodec<PressBlock> getCodec() { return CODEC; }
    protected BlockRenderType getRenderType(BlockState state) { return BlockRenderType.MODEL; }
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) { return new PressEntity(pos, state); }
    protected void appendProperties(StateManager.Builder<Block, BlockState> b) { b.add(VESSEL, FILL, LOADED, OUTPUT); }

    @Override public ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
            PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ItemActionResult.FAIL;
        if (!world.isClient && world.getBlockEntity(pos) instanceof PressEntity press)
            press.use(player, hand, hit.getPos().y - pos.getY() < .4);
        return ItemActionResult.success(world.isClient);
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld w, BlockPos p, Random random) {
        if (w.getBlockEntity(p) instanceof PressEntity press) press.finish();
    }

    @Override protected void onStateReplaced(BlockState state, World w, BlockPos p, BlockState next, boolean moved) {
        if (!state.isOf(next.getBlock()) && !w.isClient && w.getBlockEntity(p) instanceof PressEntity press)
            press.scatter();
        super.onStateReplaced(state, w, p, next, moved);
    }
}
