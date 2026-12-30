package net.thenotfish.alkimicraft.glass;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.wonders.AshWonders;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.minecraft.state.property.Properties.HORIZONTAL_FACING;
import static net.thenotfish.alkimicraft.glass.Glassworks.*;

/** The mouth is the front centre of a hollow ring. A low hearth can later take a vaulted roof. */
public final class KilnStructure {
    public enum Form {
        MISSING_BASE, MISSING_WALL, BLOCKED, OPEN, MISSING_ROOF, VAULTED;
        boolean usable() { return this == OPEN || this == VAULTED; }
    }

    private KilnStructure() {}

    static boolean base(BlockState b) {
        return b.isOf(KILN_BRICKS) || b.isOf(AshWonders.BOUND) || b.isOf(Blocks.COBBLESTONE)
                || b.isIn(BlockTags.BASE_STONE_OVERWORLD) || b.isOf(Blocks.BRICKS)
                || b.isOf(BlockInit.SEDIMENTARY_ROCK) || b.isOf(BlockInit.SILTSTONE)
                || b.isOf(BlockInit.CALCAREOUS_SANDSTONE);
    }

    public static Form inspect(World world, BlockPos mouth, Direction front) {
        var centre = mouth.offset(front.getOpposite());
        if (!LoadedChunks.covers(world, centre, 1) || !LoadedChunks.contains(world, mouth.offset(front)))
            return Form.BLOCKED;
        if (!world.isAir(centre) || !world.isAir(mouth.offset(front))) return Form.BLOCKED;
        var side = front.rotateYClockwise();
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (!base(world.getBlockState(centre.add(x, -1, z)))) return Form.MISSING_BASE;
        }
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) {
            if (x == 0 && (z == 0 || z == 1)) continue;
            var state = world.getBlockState(centre.offset(side, x).offset(front, z));
            if (state.isOf(KILN_BRICKS)) continue;
            if (z == 1 && state.isOf(ANNEALING_CHAMBER) && state.get(HORIZONTAL_FACING) == front) continue;
            return Form.MISSING_WALL;
        }
        if (world.isAir(centre.up())) return Form.OPEN;
        if (!world.getBlockState(centre.up()).isOf(KILN_CROWN) || !world.isAir(centre.up(2))) return Form.BLOCKED;
        for (var direction : Direction.Type.HORIZONTAL)
            if (!world.getBlockState(centre.up().offset(direction)).isOf(KILN_BRICKS)) return Form.MISSING_ROOF;
        return Form.VAULTED;
    }

    static boolean insulated(World world, BlockPos centre) {
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1})
            if (!world.getBlockState(centre.add(x, -1, z)).isOf(AshWonders.BOUND)) return false;
        return true;
    }
}
