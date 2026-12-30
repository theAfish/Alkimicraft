package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;

public final class DryingRack extends BranchRack {
    public static final IntProperty TUFTS = IntProperty.of("tufts", 0, 4);
    public static final IntProperty PROGRESS = IntProperty.of("progress", 0, 6);
    private static final MapCodec<DryingRack> CODEC = createCodec(DryingRack::new);

    public DryingRack() { this(rackSettings()); }
    private DryingRack(Settings settings) { super(settings, 14, 3); }
    @Override protected MapCodec<DryingRack> getCodec() { return CODEC; }
    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(PROGRESS);
    }
    @Override IntProperty count() { return TUFTS; }
    @Override Item input() { return ItemInit.WET_PLUME_FIBER; }
    @Override Item output(BlockState state) {
        return state.get(PROGRESS) == 6 ? ItemInit.PLUME_FIBER : input();
    }
    @Override BlockState change(BlockState state, int amount) {
        return state.with(TUFTS, amount).with(PROGRESS, 0);
    }
    @Override void loaded(ServerWorld world, BlockPos pos) {
        world.scheduleBlockTick(pos, this, 100);
    }

    static int rate(ServerWorld world, BlockPos pos) {
        if (!world.getDimension().hasSkyLight() || world.getTimeOfDay() % 24000 >= 12000
                || !DryClimate.exposed(world, pos) || world.hasRain(pos.up())) return 0;
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return 1;
        if (DryClimate.get(world).rainAt(pos) > .01f) return 0;
        // Sample the open air just above the rail, so the rack does not shelter itself.
        return AshWind.strength(world, pos.up()) >= .30f ? 2 : 1;
    }

    @Override protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (state.get(TUFTS) == 0 || state.get(PROGRESS) == 6) return;
        int next = Math.min(6, state.get(PROGRESS) + rate(world, pos));
        if (next != state.get(PROGRESS)) world.setBlockState(pos, state.with(PROGRESS, next), NOTIFY_LISTENERS);
        if (next < 6) loaded(world, pos);
    }
}
