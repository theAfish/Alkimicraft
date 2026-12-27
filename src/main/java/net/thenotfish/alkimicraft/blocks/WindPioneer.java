package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.weather.AshWind;

import static net.minecraft.state.property.Properties.AGE_3;

/** Growing tips dry out in sustained wind. Established colonies are hardy. */
public final class WindPioneer extends AshPioneer {
    public static final IntProperty STRESS = IntProperty.of("wind_stress", 0, 8);
    private static final IntProperty PROGRESS = IntProperty.of("progress", 0, 3);
    private final boolean moss;

    public WindPioneer(Kind kind) {
        super(kind);
        moss = kind == Kind.CINDERMOSS;
        setDefaultState(getDefaultState().with(STRESS, 0).with(PROGRESS, 0).with(BrushBarrier.GRID, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PROGRESS, BrushBarrier.GRID);
    }

    @Override protected IntProperty healthProperty() { return STRESS; }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        float wind = AshWind.strength(world, pos);
        tick(state, world, pos, random, wind, wind);
    }

    public void tickInWind(BlockState state, ServerWorld world, BlockPos pos, Random random, float wind) {
        // A supplied gust gates progress. The plant still observes local conditions.
        tick(state, world, pos, random, wind, AshWind.strength(world, pos));
    }

    private void tick(BlockState state, ServerWorld world, BlockPos pos, Random random, float gust, float localWind) {
        int age = state.get(AGE_3);
        if (age == 3 || !state.canPlaceAt(world, pos)) return;
        float gustLimit = moss ? .70f : age == 0 ? .50f : .65f;
        if (!PlantVitality.canGrow(world, pos, state, localWind) || gust > gustLimit) {
            world.scheduleBlockTick(pos, this, 20 * 20);
            return;
        }
        // Sample long cleaning stages in quarters so new shelter helps in mid-stage.
        if (moss) {
            int phase = state.get(PROGRESS);
            state = state.with(PROGRESS, (phase + 1) % 4);
            if (phase < 3) {
                world.setBlockState(pos, state, Block.NOTIFY_LISTENERS);
                world.scheduleBlockTick(pos, this, delay(world, pos) * 20);
                return;
            }
        }
        growIfReady(state, world, pos, random, localWind);
    }
}
