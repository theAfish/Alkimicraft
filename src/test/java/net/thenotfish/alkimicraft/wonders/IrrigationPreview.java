package net.thenotfish.alkimicraft.wonders;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.color.world.BiomeColors;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.item.BucketItem;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.blocks.IrrigatedPlantsTrial;
import net.thenotfish.alkimicraft.blocks.IrrigationChannel;
import net.thenotfish.alkimicraft.blocks.WaterBasinTrial;
import net.thenotfish.alkimicraft.blocks.WaterCistern;
import net.thenotfish.alkimicraft.water.SoilTrial;

import static net.minecraft.state.property.Properties.*;
import static net.thenotfish.alkimicraft.init.BlockInit.*;

/** runWonderClient -PirrigationPreview builds a small terrace in the disposable camp save. */
final class IrrigationPreview {
    private static BlockPos tank(BlockPos junction) {
        return junction.add(2, 1, 2);
    }

    static BlockPos build(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        var sky = new BlockPos((player.getBlockX() & ~15) + 8, 200, (player.getBlockZ() & ~15) + 8);
        WaterBasinTrial.dry(player, sky);
        IrrigatedPlantsTrial.dry(world, sky);
        SoilTrial.dry(world, sky);

        var p = BranchCamp.build(player).north(8);
        player.getInventory().clear();
        for (int x = -5; x <= 6; x++) for (int z = -4; z <= 3; z++) {
            var at = p.add(x, 0, z);
            world.removeBlock(at, false);
            int wear = Math.floorMod(7*x + 11*z + 3*x*z, 13);
            boolean bed = x >= -2 && x <= 3 && z >= -2;
            var soil = bed ? SANDY_LOAM : wear < 3 ? LOAMY_SAND : ASH_BLOCK;
            world.setBlockState(at.down(), soil.getDefaultState());
            if (bed || wear > 3) continue;
            if (wear < 3) world.setBlockState(at, PLUMEGRASS.getDefaultState().with(AGE_3, 2 + wear%2));
            else world.setBlockState(at, EMBERBUD.getDefaultState().with(AGE_3, 3));
        }

        // Stone retaining wall and a plank sill beneath the tank and headrace.
        for (int x = -1; x <= 4; x++) for (int z = 1; z <= 3; z++) {
            var at = p.add(x, 0, z);
            if (x == -1 || x == 4 || z == 3) {
                world.setBlockState(at, LOAMY_SAND.getDefaultState());
                var plant = x == -1 && z == 1 || x == 4 && z == 2 ? FROSTBELL : PLUMEGRASS;
                if (x != 1 && x != 2) world.setBlockState(at.up(), plant.getDefaultState().with(AGE_3, 3));
            } else {
                var sill = z == 2 ? DESERT_POPLAR_PLANKS : x%2 == 0 ? SILTSTONE : SEDIMENTARY_ROCK;
                world.setBlockState(at, sill.getDefaultState());
            }
        }
        // Three wooden segments spill into a stone T, then two fired-clay arms.
        world.setBlockState(tank(p), WATER_CISTERN.getDefaultState().with(WaterCistern.LEVEL, 12));
        for (var at : new BlockPos[]{p.add(1,1,2), p.add(0,1,2), p.add(0,1,1)})
            world.setBlockState(at, IRRIGATION_CHANNEL.getDefaultState());
        for (int x = -1; x <= 2; x++) world.setBlockState(p.add(x,0,0), STONE_CHANNEL.getDefaultState());
        for (int x : new int[]{-2,3}) for (int z = -2; z <= 0; z++)
            world.setBlockState(p.add(x,0,z), TERRACOTTA_CHANNEL.getDefaultState());
        return p;
    }

    // Let skylight settle after excavating the terrace before planting the crops.
    static void plant(ServerWorld world, BlockPos p) {
        for (int x = -1; x <= 2; x++) for (int z = -2; z <= -1; z++) {
            var at = p.add(x, 0, z);
            if (x <= 0) {
                world.setBlockState(at.down(), Blocks.FARMLAND.getDefaultState());
                world.setBlockState(at, Blocks.WHEAT.getDefaultState().with(AGE_7, 2 - x - z));
            } else {
                world.setBlockState(at.down(), SANDY_LOAM.getDefaultState());
                world.setBlockState(at, FERTILE_BEANS.getDefaultState().with(AGE_7, 4 + 2*x + z));
            }
        }
    }

    static void release(ServerWorld world, BlockPos junction) {
        var pos = tank(junction);
        var open = world.getBlockState(pos).with(OPEN, true);
        world.setBlockState(pos, open);
        WATER_CISTERN.scheduledTick(open, world, pos, world.random);
        check(world, junction, true);
    }

    // The open front shows the wetting depth as well as the water line.
    static void prepareSoak(ServerWorld world, BlockPos centre) {
        for (int x = -5; x <= 5; x++) {
            for (int z = -4; z <= 3; z++) {
                var at = centre.add(x, 0, z);
                for (int y = 2; y >= -2; y--) world.removeBlock(at.up(y), false);
                world.setBlockState(at.down(3), SEDIMENTARY_ROCK.getDefaultState());
                if (z < 0) continue;
                if (z == 3) {
                    boolean post = Math.abs(x) == 5;
                    world.setBlockState(at.down(), SEDIMENTARY_ROCK.getDefaultState());
                    world.setBlockState(at, (post ? STRIPPED_DESERT_POPLAR_LOG : Blocks.STONE_BRICKS).getDefaultState());
                    world.setBlockState(at.up(), (post ? STRIPPED_DESERT_POPLAR_LOG : DESERT_POPLAR_SLAB).getDefaultState());
                } else if (Math.abs(x) == 2) {
                    world.setBlockState(at.down(2), SEDIMENTARY_ROCK.getDefaultState());
                    world.setBlockState(at.down(), DESERT_POPLAR_PLANKS.getDefaultState());
                } else {
                    var soil = x >= 3 ? Blocks.SAND : x <= -3 ? Blocks.DIRT : ASH_BLOCK;
                    world.setBlockState(at.down(2), soil.getDefaultState());
                    world.setBlockState(at.down(), soil.getDefaultState());
                }
            }
        }
        for (var item : world.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                new net.minecraft.util.math.Box(centre).expand(6), e -> true)) item.discard();
    }

    static void pour(ServerWorld world, BlockPos centre) {
        var bucket = (BucketItem) Items.WATER_BUCKET;
        for (int x : new int[]{4, 0, -4}) {
            var pos = centre.add(x, 0, 0);
            if (!world.isAir(pos) || !bucket.placeFluid(null, world, pos, null))
                throw new AssertionError("Could not pour water at " + pos);
        }
    }

    static void waterCrop(ServerWorld world, BlockPos centre) {
        var pos = centre.east(4);
        world.setBlockState(pos.down(), Blocks.FARMLAND.getDefaultState());
        world.setBlockState(pos, Blocks.WHEAT.getDefaultState().with(AGE_7, 7));
        if (!((BucketItem) Items.WATER_BUCKET).placeFluid(null, world, pos, null)
                || !world.getBlockState(pos).isOf(Blocks.WHEAT))
            throw new AssertionError("Crop could not share its cell with a pour");
    }

    static void checkModels(MinecraftClient client, BlockPos p, boolean wet) {
        var drop = p.add(0,1,1);
        var still = Identifier.ofVanilla("block/water_still");
        var flow = Identifier.ofVanilla("block/water_flow");
        for (var pos : new BlockPos[]{tank(p), drop, p, p.add(-2,0,-2)}) {
            var state = client.world.getBlockState(pos);
            if (RenderLayers.getBlockLayer(state) != RenderLayer.getTranslucent()
                    || client.getBlockColors().getColor(state, client.world, pos, 0)
                    != BiomeColors.getWaterColor(client.world, pos))
                throw new AssertionError("Incorrect water layer or biome tint for " + state);
            var model = client.getBlockRenderManager().getModel(state);
            boolean surface = false, waterfall = false;
            for (var quad : model.getQuads(state, null, Random.create(0))) {
                var id = quad.getSprite().getContents().getId();
                surface |= id.equals(still);
                waterfall |= id.equals(flow);
                if (quad.getColorIndex() != (id.equals(still) || id.equals(flow) ? 0 : -1))
                    throw new AssertionError("Incorrect tint index on " + id);
            }
            if (surface != (wet || state.isOf(WATER_CISTERN)) || waterfall != (wet && pos.equals(drop)))
                throw new AssertionError("Incorrect water sprites on " + state);
        }
    }

    static void check(World world, BlockPos p, boolean wet) {
        var tank = world.getBlockState(tank(p));
        if (!tank.isOf(WATER_CISTERN) || tank.get(OPEN) != wet || tank.get(WaterCistern.LEVEL) != (wet ? 9 : 12))
            throw new AssertionError("Incorrect water charge for thirteen segments: " + tank);
        for (var at : new BlockPos[]{p.add(0,1,1), p, p.add(-2,0,-2), p.add(3,0,-2)}) {
            var state = world.getBlockState(at);
            if (!(state.getBlock() instanceof IrrigationChannel) || IrrigationChannel.isWet(state) != wet)
                throw new AssertionError("Unexpected irrigation state at " + at + ": " + state);
        }
        var wheat = world.getBlockState(p.add(0,-1,-2));
        if (!world.getBlockState(p.add(1,0,-2)).isOf(FERTILE_BEANS))
            throw new AssertionError("Missing crop on the loam bed");
        if (!wheat.isOf(Blocks.FARMLAND) || wheat.get(MOISTURE) != (wet ? 7 : 0))
            throw new AssertionError("Unexpected field moisture: " + wheat);
    }
}
