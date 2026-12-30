package net.thenotfish.alkimicraft.wonders;

import net.minecraft.block.*;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.blocks.DryingRack;
import net.thenotfish.alkimicraft.blocks.LoamySandBlock;
import net.thenotfish.alkimicraft.blocks.PressBlock;
import net.thenotfish.alkimicraft.blocks.StonePile;
import net.thenotfish.alkimicraft.blocks.StickRack;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshWind;

import static net.minecraft.state.property.Properties.*;
import static net.thenotfish.alkimicraft.init.BlockInit.*;

/** runWonderClient -PbranchPreview only builds in a brand-new test save. */
final class BranchCamp {
    static void workshop(ServerWorld w, BlockPos p) {
        var samples = new BlockState[]{
                STONE_PILE.getDefaultState().with(StonePile.COURSES, 3),
                STONE_MORTAR.getDefaultState(), GRINDING_TABLE.getDefaultState(),
                PRESS.getDefaultState().with(PressBlock.VESSEL, 1).with(PressBlock.FILL, 3),
                PRESS.getDefaultState().with(PressBlock.VESSEL, 2).with(PressBlock.FILL, 2)
                        .with(PressBlock.LOADED, true).with(PressBlock.OUTPUT, true),
                face(HARVEST_FRAME, Direction.NORTH), BRUSH_BARRIER.getDefaultState()
        };
        for (int x = -15; x <= 7; x++) for (int z = -5; z <= 3; z++) {
            w.setBlockState(p.add(x, -1, z), (z == 0 ? BARREN_LOAM : Blocks.TUFF).getDefaultState());
            if (z == 3) for (int y = 0; y < 4; y++) w.setBlockState(p.add(x, y, z), Blocks.DEEPSLATE.getDefaultState());
        }
        for (int i = 0; i < samples.length; i++) w.setBlockState(p.add(i-3, 0, 0), samples[i]);
        for (int n = 0; n <= 4; n++) w.setBlockState(p.add(-9-n, 0, 0),
                face(DRYING_RACK, Direction.NORTH).with(DryingRack.TUFTS, n));
        var rooted = LOAMY_SAND.getDefaultState().with(LoamySandBlock.ROOTED, true);
        for (int x = 8; x <= 14; x++) for (int z = -5; z <= 3; z++) {
            w.setBlockState(p.add(x, -1, z), Blocks.TUFF.getDefaultState());
            if (z == 2) for (int y = 0; y < 4; y++) w.setBlockState(p.add(x, y, z), Blocks.DEEPSLATE.getDefaultState());
        }
        var details = new BlockState[]{SEDIMENTARY_ROCK.getDefaultState(), rooted.with(EAST, true),
                rooted.with(WEST, true), face(MICROSCOPE, Direction.WEST),
                GOLD_CLUSTER.getDefaultState().with(FACING, Direction.UP)};
        for (int i=0; i<details.length; i++) w.setBlockState(p.add(i+9,0,0), details[i], Block.NOTIFY_LISTENERS);
    }

    // Repeat the same 32 x 32 plot, camera and lighting across resource revisions.
    static void dense(ServerWorld w, BlockPos p) {
        var surfaces = new BlockState[]{
                face(DRYING_RACK, Direction.NORTH).with(DryingRack.TUFTS, 4),
                face(STICK_RACK, Direction.NORTH).with(StickRack.STICKS, 16),
                face(BRANCH_ROOF, Direction.NORTH), along(WATTLE_WALL, Direction.Axis.X)
        };
        for (int x = -16; x < 16; x++) for (int z = -16; z < 16; z++) {
            var at = p.add(x, 0, z);
            w.setBlockState(at, along(BRANCH_DECK, Direction.Axis.X));
            w.setBlockState(at.up(), surfaces[(x + z) & 3]);
        }
    }
    private static BlockState along(Block block, Direction.Axis axis) {
        return block.getDefaultState().with(HORIZONTAL_AXIS, axis);
    }
    private static BlockState face(Block block, Direction dir) {
        return block.getDefaultState().with(HORIZONTAL_FACING, dir);
    }

    static BlockPos build(ServerPlayerEntity player) {
        ServerWorld w = player.getServerWorld();
        // Move off the vent at the arrival point, onto the ash plain to its west.
        var location = new BlockPos(159, 0, -118);
        w.getChunk(location);
        var p = w.getTopPosition(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, location);
        for (int x = -11; x <= 11; x++) for (int z = -13; z <= 9; z++) {
            var ground = p.add(x, 0, z);
            int top = w.getTopY(Heightmap.Type.WORLD_SURFACE, ground.getX(), ground.getZ()) - p.getY();
            for (int y = top; y >= 0; y--) w.removeBlock(ground.up(y), false);
            for (int y = Math.min(-1, top-1); y <= -1; y++) w.setBlockState(ground.up(y), ASH_BLOCK.getDefaultState());
        }
        var deck = along(BRANCH_DECK, Direction.Axis.X).with(DOWN, true);
        var beam = along(BRANCH_BEAM, Direction.Axis.X);
        var post = BRANCH_POST.getDefaultState();
        for (int x = -3; x <= 2; x++) for (int z = -2; z <= 4; z++) {
            w.setBlockState(p.add(x, 0, z), deck);
            if (z < 0) continue;
            boolean gable = z == 0 || z == 4, edge = x == -3 || x == 2;
            if (edge && gable) {
                for (int y = 1; y <= 3; ++y) w.setBlockState(p.add(x, y, z), post);
            } else if (edge || gable) {
                var axis = edge ? Direction.Axis.Z : Direction.Axis.X;
                if (z != 0 || x != -1 && x != 0) {
                    w.setBlockState(p.add(x, 1, z), along(WATTLE_WALL, axis));
                    w.setBlockState(p.add(x, 2, z), along(z == 4 || edge && z != 2 ? WATTLE_WALL : BRANCH_LATTICE, axis));
                }
                w.setBlockState(p.add(x, 3, z), along(BRANCH_BEAM, axis));
            }
        }
        for (int z = -1; z <= 5; z++) for (int x = -3; x <= 2; x++) {
            int rise = Math.min(x+3, 2-x);
            if (z == 0 || z == 4) for (int y = 0; y < rise; y++)
                w.setBlockState(p.add(x, 4+y, z), along(y == 0 ? WATTLE_WALL : BRANCH_LATTICE, Direction.Axis.X));
            w.setBlockState(p.add(x, 4+rise, z), face(BRANCH_ROOF, x < 0 ? Direction.EAST : Direction.WEST));
        }
        for (int x : new int[]{4,6}) for (int z : new int[]{2,4})
            for (int y = 0; y < 4; y++) w.setBlockState(p.add(x,y,z),post);
        for (int y : new int[]{1,3}) {
            for (int z : new int[]{2,4}) w.setBlockState(p.add(5,y,z),beam);
            for (int x : new int[]{4,6}) w.setBlockState(p.add(x,y,3),along(BRANCH_BEAM,Direction.Axis.Z));
        }
        for (int x = 4; x <= 6; x++) for (int z = 2; z <= 4; z++)
            w.setBlockState(p.add(x,4,z), deck.with(DOWN, x != 5 || z != 3));
        for (int y = 0; y <= 4; y++) w.setBlockState(p.add(4,y,1),face(BRANCH_LADDER,Direction.NORTH));
        for (int z : new int[]{2,4}) w.setBlockState(p.add(6,5,z),post);
        w.setBlockState(p.add(6,5,3),along(BRANCH_BEAM, Direction.Axis.Z));
        w.setBlockState(p.add(6,6,2),WIND_VANE.getDefaultState());

        var rack = face(DRYING_RACK,Direction.NORTH).with(DryingRack.TUFTS,4);
        w.setBlockState(p.add(-3,1,-2),rack);
        w.setBlockState(p.add(-2,1,-2),rack.with(DryingRack.PROGRESS,6));
        w.setBlockState(p.add(2,1,-2),face(STICK_RACK,Direction.NORTH).with(StickRack.STICKS,14));
        w.setBlockState(p.add(1,1,-2),face(STICK_RACK,Direction.NORTH).with(StickRack.STICKS,7));
        w.setBlockState(p.add(-3,0,-5),TIPI_FIRE.getDefaultState().with(LIT,true));
        for (int x : new int[]{-1,0}) w.setBlockState(p.add(x,0,-3),face(BRANCH_ROOF,Direction.SOUTH));
        for (int x = -8; x <= 8; x++) for (int z = -7; z <= 5; z++) {
            if (x > -5 && (x < 3 || z > 0) || Math.floorMod(29*x + 17*z + x*z, 7) > 3) continue;
            var at = p.add(x,0,z);
            if (Math.floorMod(x+z,4) == 0) w.setBlockState(at,EMBERBUD.getDefaultState().with(AGE_3,3));
            else {
                w.setBlockState(at.down(),Blocks.SAND.getDefaultState());
                w.setBlockState(at,PLUMEGRASS.getDefaultState().with(AGE_3,3));
            }
        }
        int slot = 0;
        for (var block : new Block[]{BRANCH_POST,BRANCH_BEAM,WATTLE_WALL,BRANCH_LATTICE,BRANCH_DECK,
                BRANCH_ROOF,BRANCH_LADDER,WIND_VANE,STICK_RACK,DRYING_RACK}) {
            player.getInventory().setStack(slot == 9 ? 18 : slot,new ItemStack(block,16));
            slot++;
        }
        player.getInventory().setStack(19,new ItemStack(Items.STICK,64));
        player.getInventory().setStack(20,new ItemStack(ItemInit.WET_PLUME_FIBER,16));
        player.getInventory().setStack(21,new ItemStack(ItemInit.PLANT_GUIDE));
        return p;
    }

    static void check(World world, BlockPos p) {
        var at = p.add(6,6,2);
        if (world.getBlockEntity(at) == null || AshWind.strength(world, at) <= 0
                || !world.getBlockState(p.add(4,2,1)).isOf(BRANCH_LADDER)
                || !world.getBlockState(p.add(-2,1,-2)).isOf(DRYING_RACK))
            throw new AssertionError("Missing or sheltered camp fixtures " + at);
    }
}
