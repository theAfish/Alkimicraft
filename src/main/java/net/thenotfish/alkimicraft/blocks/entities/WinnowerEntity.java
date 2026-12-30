package net.thenotfish.alkimicraft.blocks.entities;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.Sieve;
import net.thenotfish.alkimicraft.blocks.Winnower;
import net.thenotfish.alkimicraft.init.BlockEntityInit;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.weather.AshWind;

/** Transient rendering state only. The trays and nets hold all materials in their block states. */
public final class WinnowerEntity extends BlockEntity {
    private long sampled = -10;
    private int flow;

    public WinnowerEntity(BlockPos pos, BlockState state) { super(BlockEntityInit.WINNOWER, pos, state); }

    public int flow() { return flow; }

    public boolean sample(AshWind.Weather wind, boolean raining) {
        if (world == null || world.getTime() - sampled < 7) return false;
        sampled = world.getTime();
        var top = world.getBlockState(pos.up());
        boolean covered = !top.isAir() && !top.isOf(BlockInit.SIEVE)
                || world.getTopY(Heightmap.Type.WORLD_SURFACE, pos.getX(), pos.getZ()) > pos.getY() + 2;
        flow = world.getRegistryKey() == AlkimiCraft.WORLD_KEY && !covered && !raining
                && Winnower.open(world, pos, getCachedState().get(Properties.HORIZONTAL_AXIS), wind)
                ? Winnower.windPercent(world, pos, wind) : 0;
        return top.isOf(BlockInit.SIEVE) && top.get(Sieve.STAGE) == Sieve.READY
                && flow >= Winnower.MIN_WIND && flow <= Winnower.MAX_WIND;
    }
}
