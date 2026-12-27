package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.*;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.minecraft.world.event.GameEvent;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.minecraft.server.world.ServerWorld;

/** One paid stick per layer. Only the lit structure needs a cooking inventory. */
public final class Kindling extends Block {
    public static final IntProperty STICKS = IntProperty.of("sticks", 1, 4);
    private static final VoxelShape LOW_PILE = createCuboidShape(2, 0, 2, 14, 2, 14);
    private static final VoxelShape HIGH_PILE = createCuboidShape(2, 0, 2, 14, 4, 14);
    private static final MapCodec<Kindling> CODEC = createCodec(Kindling::new);

    public Kindling() { this(Settings.create().strength(.15f).nonOpaque().noCollision().sounds(BlockSoundGroup.WOOD)); }
    private Kindling(Settings settings) { super(settings); }
    @Override protected MapCodec<Kindling> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(STICKS); }

    public static void init() { UseBlockCallback.EVENT.register(Kindling::placeStick); }

    public static ActionResult placeStick(PlayerEntity player, World world, Hand hand, BlockHitResult hit) {
        if (hand != Hand.MAIN_HAND || !player.isSneaking() || player.isSpectator()
                || !player.getMainHandStack().isOf(Items.STICK)) return ActionResult.PASS;
        var base = hit.getBlockPos();
        boolean adding = world.getBlockState(base).isOf(BlockInit.KINDLING);
        if (!adding && (hit.getSide() != Direction.UP || !ground(world, base))) return ActionResult.PASS;
        var pos = adding ? base : base.up();
        var old = world.getBlockState(pos);
        if (!old.isAir() && !old.isOf(BlockInit.KINDLING)) return ActionResult.PASS;
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)
                || !world.getWorldBorder().contains(pos) || world.isOutOfHeightLimit(pos)
                || !ground(world, pos.down())) return ActionResult.FAIL;
        int n = old.isAir() ? 0 : old.get(STICKS);
        if (n == 4) return ActionResult.FAIL;
        if (!world.isClient) {
            if (!world.setBlockState(pos, BlockInit.KINDLING.getDefaultState().with(STICKS, n + 1)))
                return ActionResult.FAIL;
            if (!player.isCreative()) player.getMainHandStack().decrement(1);
            world.playSound(null, pos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, .55f, .8f + .1f * n);
            world.emitGameEvent(player, GameEvent.BLOCK_PLACE, pos);
        }
        return ActionResult.SUCCESS;
    }

    private static boolean ground(WorldView world, BlockPos pos) {
        var floor = world.getBlockState(pos);
        return (floor.isOf(BlockInit.ASH_BLOCK) || floor.isOf(BlockInit.LOAMY_SAND)
                || floor.isOf(BlockInit.SANDY_LOAM) || floor.isIn(BlockTags.SAND)
                || floor.isIn(BlockTags.DIRT) || floor.isIn(BlockTags.BASE_STONE_OVERWORLD)
                || floor.isOf(Blocks.GRAVEL) || floor.isOf(Blocks.COBBLESTONE))
                && floor.isSideSolidFullSquare(world, pos, Direction.UP) && floor.getFluidState().isEmpty();
    }

    public static boolean safe(World world, BlockPos pos) {
        if (world instanceof ServerWorld server && world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                && DryClimate.exposed(server, pos) && DryClimate.get(server).rainAt(pos) > .01f) return false;
        return ground(world, pos.down()) && world.isAir(pos.up()) && world.getFluidState(pos).isEmpty()
                && !world.hasRain(pos) && !world.isOutOfHeightLimit(pos.up());
    }

    @Override protected BlockState getStateForNeighborUpdate(BlockState state, Direction side, BlockState neighbor,
            WorldAccess world, BlockPos pos, BlockPos other) {
        return side == Direction.DOWN && !ground(world, other) ? Blocks.AIR.getDefaultState() : state;
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return state.get(STICKS) <= 2 ? LOW_PILE : HIGH_PILE;
    }
}
