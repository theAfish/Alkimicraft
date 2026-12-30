package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.BlockState;
import net.minecraft.block.LadderBlock;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldView;

/** A lashed ladder can also hang from the narrow framework of a watchtower. */
public final class BranchLadder extends LadderBlock {
    public BranchLadder() { super(BranchSpan.wood().sounds(BlockSoundGroup.LADDER)); }
    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var support = world.getBlockState(pos.offset(state.get(FACING).getOpposite())).getBlock();
        return support instanceof BranchPost || support instanceof BranchSpan || super.canPlaceAt(state, world, pos);
    }
}
