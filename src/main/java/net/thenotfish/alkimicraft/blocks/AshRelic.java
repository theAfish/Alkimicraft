package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.weather.SurfaceClimate;

/** A finite remnant in a litter pocket. One stored reserve, no propagules. */
public final class AshRelic extends PlantBlock {
    public static final IntProperty SUPPLY = IntProperty.of("supply", 0, 2);
    private static final MapCodec<AshRelic> CODEC = createCodec(AshRelic::new);
    private static final VoxelShape RIPE = createCuboidShape(3, 0, 3, 13, 7, 13);
    private static final VoxelShape STUB = createCuboidShape(4, 0, 4, 12, 3, 12);

    public AshRelic(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(SUPPLY, 2));
    }

    @Override protected MapCodec<AshRelic> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(SUPPLY, PlantVitality.STRESS);
    }
    @Override protected boolean canPlantOnTop(BlockState soil, BlockView world, BlockPos pos) {
        return soil.isOf(BlockInit.ASH_BLOCK) || soil.isOf(Blocks.BASALT) || soil.isOf(Blocks.BLACKSTONE);
    }
    @Override protected VoxelShape getOutlineShape(BlockState s, BlockView w, BlockPos p, ShapeContext context) {
        return s.get(SUPPLY) == 1 ? STUB : RIPE;
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (state.get(SUPPLY) == 1 || !player.getMainHandStack().isEmpty() || !player.canModifyBlocks()
                || player.isSneaking() || player.isSpectator() || !world.canPlayerModifyAt(player, pos)) return ActionResult.PASS;
        if (!world.isClient()) {
            var next = state.get(SUPPLY) == 2 ? state.with(SUPPLY, 1) : Blocks.AIR.getDefaultState();
            if (world.getBlockState(pos) != state || !world.setBlockState(pos, next)) return ActionResult.PASS;
            var food = this == BlockInit.ASH_FUNGUS ? ItemInit.ASH_CAP : ItemInit.CINDER_LEAF;
            player.getInventory().offerOrDrop(food.getDefaultStack());
            world.playSound(null, pos, SoundEvents.BLOCK_SWEET_BERRY_BUSH_PICK_BERRIES, SoundCategory.BLOCKS, .45f, .8f);
        }
        return ActionResult.success(world.isClient());
    }

    @Override protected boolean hasRandomTicks(BlockState state) { return state.get(SUPPLY) == 1; }

    @Override protected void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || random.nextInt(6) != 0) return;
        recover(world, pos, state, DryClimate.get(world).report(world, pos), world.getTimeOfDay(), AshWind.strength(world, pos));
    }

    public static void recover(ServerWorld world, BlockPos pos, BlockState state, DryClimate.Report air, long day, float wind) {
        if (state.get(SUPPLY) != 1 || PlantVitality.stress(state) != 0 || wind > .42f
                || SurfaceClimate.nightCooling(day) < .5f || air.humidity() < .085f || !DryClimate.exposed(world, pos)
                || PlantVitality.response(world, pos, state, air, day, wind) != PlantVitality.Response.GROW) return;
        if (world.getBlockState(pos) == state) world.setBlockState(pos, state.with(SUPPLY, 0), Block.NOTIFY_LISTENERS);
    }
}
