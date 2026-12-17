package net.thenotfish.alkimicraft.structures;

import com.mojang.serialization.Codec;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.Direction;
import net.minecraft.world.gen.feature.DefaultFeatureConfig;
import net.minecraft.world.gen.feature.Feature;
import net.minecraft.world.gen.feature.util.FeatureContext;
import net.thenotfish.alkimicraft.init.BlockInit;

public class PillarFeature extends Feature<DefaultFeatureConfig> {
    private final BlockState pillarBlockState;
    private final int maxHeight;

    public PillarFeature(Codec<DefaultFeatureConfig> config, BlockState pillarBlockState, int maxHeight) {
        super(config);
        this.pillarBlockState = pillarBlockState;
        this.maxHeight = maxHeight;
    }

    @Override
    public boolean generate(FeatureContext<DefaultFeatureConfig> context) {
        var random = context.getRandom();
        var world = context.getWorld();
        var base = context.getOrigin();
        var ground = world.getBlockState(base.down());
        if (!world.isAir(base) || !(ground.isOf(BlockInit.ASH_BLOCK)
                || ground.isOf(Blocks.BLACKSTONE) || ground.isOf(Blocks.TUFF))) return false;
        int height = 1 + random.nextInt(maxHeight);
        if (base.getY() + height >= world.getTopY()) return false;
        var direction = Direction.Type.HORIZONTAL.random(random);
        for (int y = 0; y < height; y++) {
            var trunk = base.up(y);
            if (!world.isAir(trunk)) break;
            setBlockState(world, trunk, pillarBlockState);
            if (y < 2 || y == height - 1 || !random.nextBoolean()) continue;
            var fork = trunk.offset(direction);
            if (world.isAir(fork)) {
                setBlockState(world, fork, pillarBlockState.with(Properties.AXIS, direction.getAxis()));
                if (random.nextBoolean() && world.isAir(fork.up())) {
                    setBlockState(world, fork.up(), pillarBlockState);
                }
            }
            direction = direction.getOpposite();
        }
        return true;
    }
}
