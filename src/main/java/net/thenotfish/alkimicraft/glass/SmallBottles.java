package net.thenotfish.alkimicraft.glass;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.BlockMirror;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.minecraft.world.WorldAccess;
import net.minecraft.world.WorldView;
import net.minecraft.world.event.GameEvent;

import static net.thenotfish.alkimicraft.glass.Glassworks.SMALL_BOTTLES;

/** Bits 1, 2, 4 and 8 mark NW, NE, SW and SE. Empty slots stay clickable through to the shelf. */
public final class SmallBottles extends Block {
    private static final MapCodec<SmallBottles> CODEC = createCodec(SmallBottles::new);
    public static final IntProperty SLOTS = IntProperty.of("slots", 1, 15);
    private static final VoxelShape[] SHAPES = new VoxelShape[16];
    static {
        SHAPES[0] = VoxelShapes.empty();
        for (int i = 0; i < 4; i++) {
            int x = (i & 1) == 0 ? 4 : 12;
            int z = (i & 2) == 0 ? 4 : 12;
            var bottle = VoxelShapes.union(
                    createCuboidShape(x-2.5,0,z-2.5,x+2.5,4,z+2.5),
                    createCuboidShape(x-1.75,4,z-1.75,x+1.75,5,z+1.75),
                    createCuboidShape(x-.85,5,z-.85,x+.85,7,z+.85),
                    createCuboidShape(x-1.32,7,z-1.32,x+1.32,8,z+1.32));
            for (int mask = 0; mask < (1 << i); mask++)
                SHAPES[mask | (1 << i)] = VoxelShapes.union(SHAPES[mask], bottle);
        }
    }

    SmallBottles(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(SLOTS, 1));
    }

    @Override protected MapCodec<SmallBottles> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(SLOTS); }
    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPES[state.get(SLOTS)];
    }
    @Override public ItemStack getPickStack(WorldView world, BlockPos pos, BlockState state) {
        return Items.GLASS_BOTTLE.getDefaultStack();
    }

    @Override protected boolean canPlaceAt(BlockState state, WorldView world, BlockPos pos) {
        var below = pos.down();
        return world.getBlockState(below).isSideSolidFullSquare(world, below, Direction.UP);
    }
    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbour,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !state.canPlaceAt(world, pos) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override protected BlockState rotate(BlockState state, BlockRotation rotation) {
        int mask = state.get(SLOTS);
        for (int n = rotation.rotate(0, 4); n > 0; n--)
            mask = (mask & 1) << 1 | (mask & 2) << 2 | (mask & 8) >> 1 | (mask & 4) >> 2;
        return state.with(SLOTS, mask);
    }
    @Override protected BlockState mirror(BlockState state, BlockMirror mirror) {
        int mask = state.get(SLOTS);
        return switch (mirror) {
            case LEFT_RIGHT -> state.with(SLOTS, (mask & 3) << 2 | (mask & 12) >> 2);
            case FRONT_BACK -> state.with(SLOTS, (mask & 5) << 1 | (mask & 10) >> 1);
            default -> state;
        };
    }

    static boolean accepts(ItemStack stack) {
        // A block state cannot preserve names or other custom components.
        return stack.isOf(Items.GLASS_BOTTLE) && stack.getComponentChanges().isEmpty();
    }

    private static int nearest(BlockPos pos, BlockHitResult hit, int available) {
        var delta = hit.getPos().subtract(pos.getX()+.5, pos.getY(), pos.getZ()+.5);
        int target = (delta.x > 0 ? 1 : 0) | (delta.z > 0 ? 2 : 0);
        int next = Math.abs(delta.x) < Math.abs(delta.z) ? 1 : 2;
        for (int offset : new int[]{0, next, 3 ^ next, 3}) {
            int bit = 1 << (target ^ offset);
            if ((available & bit) != 0) return bit;
        }
        return 0;
    }

    static ActionResult place(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        var stack = player.getStackInHand(hand);
        if (!accepts(stack) || player.isSpectator()) return ActionResult.PASS;
        var clicked = hit.getBlockPos();
        boolean direct = world.getBlockState(clicked).isOf(SMALL_BOTTLES);
        if (!direct && hit.getSide() != Direction.UP) return ActionResult.PASS;
        var pos = direct ? clicked : clicked.up();
        var old = world.getBlockState(pos);
        // Sneaking starts a set. Normal use still fills bottles and works on the press.
        if (!old.isOf(SMALL_BOTTLES) && (!player.isSneaking() || !old.isAir())) return ActionResult.PASS;
        int mask = old.isAir() ? 0 : old.get(SLOTS);
        if (mask == 15 || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)
                || !world.getWorldBorder().contains(pos) || world.isOutOfHeightLimit(pos)) return ActionResult.FAIL;
        var state = SMALL_BOTTLES.getDefaultState().with(SLOTS, mask | nearest(pos, hit, 15 ^ mask));
        if (!state.canPlaceAt(world, pos)) return ActionResult.PASS;
        if (!world.isClient) {
            if (!world.setBlockState(pos, state)) return ActionResult.FAIL;
            stack.decrementUnlessCreative(1, player);
            world.playSound(null, pos, SoundEvents.BLOCK_GLASS_PLACE, SoundCategory.BLOCKS, .45f, 1.35f);
            world.emitGameEvent(player, GameEvent.BLOCK_PLACE, pos);
        }
        return ActionResult.SUCCESS;
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player,
                                            BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty() || !player.getOffHandStack().isEmpty() || player.isSpectator()
                || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ActionResult.PASS;
        if (!world.isClient) {
            if (world.getBlockState(pos) != state) return ActionResult.FAIL;
            int mask = state.get(SLOTS);
            int left = mask ^ nearest(pos, hit, mask);
            if (!(left == 0 ? world.removeBlock(pos, false) : world.setBlockState(pos, state.with(SLOTS, left))))
                return ActionResult.FAIL;
            var bottle = Items.GLASS_BOTTLE.getDefaultStack();
            if (!player.isCreative() || !player.getInventory().contains(bottle)) player.getInventory().offerOrDrop(bottle);
            world.playSound(null, pos, SoundEvents.ITEM_BOTTLE_FILL, SoundCategory.BLOCKS, .24f, 1.6f);
            world.emitGameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return ActionResult.success(world.isClient);
    }
}
