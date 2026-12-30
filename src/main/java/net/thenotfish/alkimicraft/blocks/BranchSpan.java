package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;

import static net.minecraft.state.property.Properties.HORIZONTAL_AXIS;

/** The axis runs along the sticks. Screens and beams meet a post on the same centre line. */
public class BranchSpan extends Block {
    public enum Kind {
        BEAM(6, 12, 16, 0), WALL(6, 0, 16, .66f), LATTICE(6, 0, 16, .24f),
        DECK(0, 12, 16, 0);

        final VoxelShape alongX, alongZ;
        final float shelter;
        Kind(int inset, int bottom, int top, float shelter) {
            alongX = createCuboidShape(0, bottom, inset, 16, top, 16 - inset);
            alongZ = createCuboidShape(inset, bottom, 0, 16 - inset, top, 16);
            this.shelter = shelter;
        }
    }

    private final Kind kind;
    private final MapCodec<BranchSpan> codec;

    static Settings wood() {
        return Settings.create().nonOpaque().strength(.55f).sounds(BlockSoundGroup.WOOD).mapColor(MapColor.SPRUCE_BROWN);
    }

    public BranchSpan(Kind kind) {
        this(kind, wood());
    }

    protected BranchSpan(Kind kind, Settings settings) {
        super(settings);
        this.kind = kind;
        codec = createCodec(s -> new BranchSpan(kind, s));
    }

    @Override protected MapCodec<? extends BranchSpan> getCodec() { return codec; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(HORIZONTAL_AXIS);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        Direction side = ctx.getSide();
        Direction.Axis axis = side.getAxis().isHorizontal() ? side.getAxis()
                : ctx.getHorizontalPlayerFacing().rotateYClockwise().getAxis();
        return getDefaultState().with(HORIZONTAL_AXIS, axis);
    }

    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90, COUNTERCLOCKWISE_90 -> state.cycle(HORIZONTAL_AXIS);
            default -> state;
        };
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(HORIZONTAL_AXIS) == Direction.Axis.X ? kind.alongX : kind.alongZ;
    }

    @Override protected boolean isSideInvisible(BlockState state, BlockState other, Direction side) {
        if (!other.isOf(this)) return false;
        if (kind == Kind.DECK) return side.getAxis().isHorizontal();
        return kind != Kind.LATTICE && state.get(HORIZONTAL_AXIS) == other.get(HORIZONTAL_AXIS)
                && (side.getAxis() == state.get(HORIZONTAL_AXIS) || kind == Kind.WALL && side.getAxis().isVertical());
    }

    public boolean screen() { return kind.shelter > 0; }

    public float shelter(BlockState state, double dx, double dz) {
        return kind.shelter * (float) Math.abs(state.get(HORIZONTAL_AXIS) == Direction.Axis.X ? dz : dx);
    }
}
