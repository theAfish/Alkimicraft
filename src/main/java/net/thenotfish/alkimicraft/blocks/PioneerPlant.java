package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;

public final class PioneerPlant extends PlantBlock {
    public enum Kind { LICHEN, CRUST, GLASSWORT, RESURRECTION }
    public static final BooleanProperty SPENT = BooleanProperty.of("spent");
    // Only undo soil improvements created by this stand.
    public static final BooleanProperty IMPROVED = BooleanProperty.of("improved");
    private final Kind kind;

    public PioneerPlant(Kind kind) {
        this(kind, Settings.create().ticksRandomly().noCollision().nonOpaque().sounds(BlockSoundGroup.GRASS));
    }

    private PioneerPlant(Kind kind, Settings settings) {
        super(settings);
        this.kind = kind;
        setDefaultState(getDefaultState().with(Properties.AGE_3, 0).with(SPENT, false).with(IMPROVED, false));
    }

    @Override protected MapCodec<PioneerPlant> getCodec() {
        return createCodec(settings -> new PioneerPlant(kind, settings));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(Properties.AGE_3, SPENT, IMPROVED);
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return kind == Kind.CRUST || kind == Kind.LICHEN ? createCuboidShape(0, 0, 0, 16, 1, 16)
                : createCuboidShape(2, 0, 2, 14, 4 + 3 * state.get(Properties.AGE_3), 14);
    }

    @Override protected boolean canPlantOnTop(BlockState soil, BlockView world, BlockPos pos) {
        return switch (kind) {
            case LICHEN -> soil.isOf(Blocks.COBBLESTONE) || soil.isOf(Blocks.STONE) || soil.isOf(Blocks.GRAVEL);
            case CRUST -> soil.isOf(Blocks.SAND) || soil.isOf(Blocks.GRAVEL) || soil.isOf(BlockInit.SALINE_SAND) || soil.isOf(BlockInit.LOAMY_SAND);
            case GLASSWORT -> soil.isOf(Blocks.SAND) || soil.isOf(BlockInit.SALINE_SAND);
            case RESURRECTION -> soil.isOf(BlockInit.LOAMY_SAND) || soil.isOf(BlockInit.SANDY_LOAM);
        };
    }

    private enum Condition { GROW, BRACKISH, DARK, DRY, BRINE, SALT, SHELTER, ROCK, SUPPORT, FLUSH, READY, ROOTS, EDGE }

    private Condition inspect(World world, BlockPos pos, BlockState soil, int age) {
        boolean fresh = false, brine = false, shelter = false;
        for (BlockPos p : BlockPos.iterate(pos.add(-2, -1, -2), pos.add(2, 0, 2))) {
            if (!world.isChunkLoaded(p)) return Condition.EDGE;
            var neighbor = world.getBlockState(p);
            var fluid = neighbor.getFluidState().getFluid();
            fresh |= fluid == Fluids.WATER || fluid == Fluids.FLOWING_WATER;
            brine |= fluid == FluidInit.TOXIC_SEWAGE_STILL || fluid == FluidInit.TOXIC_SEWAGE_FLOW;
            shelter |= neighbor.isOf(BlockInit.DESERT_POPLAR_LOG)
                    || neighbor.isOf(BlockInit.SEA_BUCKTHORN) && neighbor.get(SeaBuckthorn.AGE) >= 4;
        }
        if (kind == Kind.LICHEN) {
            if (soil.isOf(Blocks.GRAVEL)) return Condition.ROCK;
            if (FallingBlock.canFallThrough(world.getBlockState(pos.down(2)))) return Condition.SUPPORT;
        }
        if (kind == Kind.GLASSWORT) {
            if (!brine && !soil.isOf(BlockInit.SALINE_SAND)) return Condition.SALT;
            if (brine && world.getBaseLightLevel(pos, 0) >= 9) return Condition.BRACKISH;
        } else if (brine || soil.isOf(BlockInit.SALINE_SAND)) return Condition.BRINE;
        if (world.getBaseLightLevel(pos, 0) < 9) return Condition.DARK;
        if (!fresh) return Condition.DRY;
        // Water and light let the grass leaf out. Shelter is needed only to flower.
        if (kind == Kind.RESURRECTION && age < 2) return Condition.GROW;
        if (soil.isOf(BlockInit.LOAMY_SAND) && soil.get(LoamySandBlock.ROOTED)) return Condition.ROOTS;
        if (kind == Kind.RESURRECTION && !shelter) return Condition.SHELTER;
        return Condition.GROW;
    }

    private Condition condition(BlockState state, World world, BlockPos pos) {
        var soil = world.getBlockState(pos.down());
        var result = inspect(world, pos, soil, state.get(Properties.AGE_3));
        if (state.get(Properties.AGE_3) == 3) {
            if (kind == Kind.LICHEN && result == Condition.ROCK) return Condition.READY;
            if (kind == Kind.GLASSWORT && result == Condition.SALT) return Condition.READY;
            if (result == Condition.GROW) {
                if (kind == Kind.GLASSWORT) return Condition.FLUSH;
                return Condition.READY;
            }
        }
        return result;
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state,
            net.minecraft.entity.LivingEntity placer, net.minecraft.item.ItemStack stack) {
        if (!world.isClient && placer instanceof PlayerEntity player) showGrowth(state, world, pos, player);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!world.isClient) showGrowth(state, world, pos, player);
        return ActionResult.SUCCESS;
    }

    private void showGrowth(BlockState state, World world, BlockPos pos, PlayerEntity player) {
        player.sendMessage(Text.translatable("pioneer.stage", state.get(Properties.AGE_3),
                Text.translatable("pioneer." + condition(state, world, pos).name().toLowerCase(java.util.Locale.ROOT))), true);
    }

    @Override public void randomTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        var soilPos = pos.down();
        var soil = world.getBlockState(soilPos);
        int age = state.get(Properties.AGE_3);
        var status = condition(state, world, pos);
        if (status == Condition.EDGE || status == Condition.ROOTS || status == Condition.SUPPORT) return;
        if (status == Condition.READY || (status == Condition.SHELTER && age == 2)) return;
        if (status == Condition.FLUSH) {
            world.setBlockState(soilPos, Blocks.SAND.getDefaultState());
            return;
        }
        if (status == Condition.BRACKISH && age == 3) return;
        if (status != Condition.GROW && status != Condition.BRACKISH) {
            if (age > 0) world.setBlockState(pos, state.with(Properties.AGE_3, age - 1));
            else if (kind == Kind.CRUST && status == Condition.BRINE && soil.isOf(Blocks.SAND))
                world.setBlockState(soilPos, BlockInit.SALINE_SAND.getDefaultState());
            else if (state.get(IMPROVED)) {
                if (kind == Kind.RESURRECTION && soil.isOf(BlockInit.SANDY_LOAM))
                    world.setBlockState(soilPos, BlockInit.LOAMY_SAND.getDefaultState());
                if (kind == Kind.CRUST && soil.isOf(BlockInit.LOAMY_SAND))
                    world.setBlockState(soilPos, Blocks.SAND.getDefaultState());
                world.setBlockState(pos, state.with(IMPROVED, false));
            }
            return;
        }
        var next = state.with(Properties.AGE_3, age + 1);
        if (kind == Kind.GLASSWORT && soil.isOf(Blocks.SAND))
            world.setBlockState(soilPos, BlockInit.SALINE_SAND.getDefaultState());
        if (age == 2) {
            switch (kind) {
                case LICHEN -> world.setBlockState(soilPos, Blocks.GRAVEL.getDefaultState());
                case CRUST -> {
                    if (!soil.isOf(BlockInit.LOAMY_SAND)) {
                        next = next.with(IMPROVED, true);
                        world.setBlockState(soilPos, BlockInit.LOAMY_SAND.getDefaultState());
                    }
                    if (!state.get(SPENT)) {
                        next = next.with(SPENT, true);
                        bud(world, pos, random);
                    }
                }
                case RESURRECTION -> {
                    if (soil.isOf(BlockInit.LOAMY_SAND)) {
                        next = next.with(IMPROVED, true);
                        world.setBlockState(soilPos, BlockInit.SANDY_LOAM.getDefaultState());
                    }
                }
                case GLASSWORT -> { }
            }
        }
        world.setBlockState(pos, next);
    }

    private void bud(ServerWorld world, BlockPos pos, Random random) {
        BlockPos target = null;
        int count = 0;
        for (var dir : Direction.Type.HORIZONTAL) {
            var p = pos.offset(dir);
            var soil = world.getBlockState(p.down());
            if (world.isAir(p) && (soil.isOf(Blocks.SAND) || soil.isOf(Blocks.GRAVEL))
                    && inspect(world, p, soil, 0) == Condition.GROW && random.nextInt(++count) == 0) target = p;
        }
        if (target != null) world.setBlockState(target, getDefaultState().with(SPENT, true));
    }
}
