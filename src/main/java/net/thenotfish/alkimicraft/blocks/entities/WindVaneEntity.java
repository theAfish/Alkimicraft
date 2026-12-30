package net.thenotfish.alkimicraft.blocks.entities;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.init.BlockEntityInit;
import net.thenotfish.alkimicraft.weather.AshWind;

/** Client-only cache for the renderer. No tick listener, saved data or updates over the network. */
public final class WindVaneEntity extends BlockEntity {
    private long sampleTime = -10;
    private float strength;

    public WindVaneEntity(BlockPos pos, BlockState state) {
        super(BlockEntityInit.WIND_VANE, pos, state);
    }
    public float strength(AshWind.Weather weather) {
        if (world != null && world.getTime() - sampleTime >= 10) {
            sampleTime = world.getTime();
            strength = AshWind.strength(world, pos, weather);
        }
        return strength;
    }
}
