package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.FallingBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;

/** Each step exposes another quarter of the sand. Old ash blocks start at zero. */
public final class AshBlock extends FallingBlock {
    public static final IntProperty CLEANED = IntProperty.of("cleaned", 0, 3);
    public static final MapCodec<AshBlock> CODEC = createCodec(AshBlock::new);

    public AshBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(CLEANED, 0));
    }

    @Override protected MapCodec<AshBlock> getCodec() { return CODEC; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(CLEANED);
    }

    public static BlockState clean(BlockState ash) {
        int progress = ash.get(CLEANED);
        return progress == 3 ? Blocks.SAND.getDefaultState() : ash.with(CLEANED, progress + 1);
    }
}
