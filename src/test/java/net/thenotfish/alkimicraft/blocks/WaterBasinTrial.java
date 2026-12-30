package net.thenotfish.alkimicraft.blocks;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.block.FluidDrainable;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.BucketItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import net.thenotfish.alkimicraft.water.SoilTrial;
import net.thenotfish.alkimicraft.water.SurfaceWater;
import org.slf4j.LoggerFactory;

public final class WaterBasinTrial {
    // The GameTest server only creates the vanilla dimensions.
    public static void verify(TestContext c) {
        var world = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(1, 3, 2));
        world.setBlockState(p.west(), Blocks.STONE.getDefaultState());
        for (int i = 0; i <= 4; i++) {
            var at = p.east(i);
            world.setBlockState(at.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(at.north(), Blocks.STONE.getDefaultState());
            world.setBlockState(at.south(), Blocks.STONE.getDefaultState());
        }
        world.setBlockState(p.down(2), Blocks.SAND.getDefaultState());
        world.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        for (var bucket : List.of(Items.WATER_BUCKET, ItemInit.WATER_WOODEN_BUCKET)) {
            c.assertTrue(((BucketItem) bucket).placeFluid(null, world, p, null)
                    && world.getFluidState(p).isOf(Fluids.WATER), "Overworld bucket soaked into sand");
            for (int i = 0; i <= 4; i++) {
                var at = p.east(i);
                var fluid = world.getFluidState(at);
                c.assertTrue(!SoilMoisture.isFinite(world, at) && fluid.getLevel() == 8 - i
                        && fluid.getHeight() == (8 - i) / 9f, "Overworld flow changed at distance " + i);
                if (i < 4) fluid.onScheduledTick(world, at);
            }
            for (int i = 0; i <= 4; i++) world.setBlockState(p.east(i), Blocks.AIR.getDefaultState());
        }
        c.assertTrue(SoilMoisture.pour(world, p.down(), false) == SoilMoisture.Pour.PASS
                && SoilMoisture.at(world, p.down()) == 0, "Infiltration escaped The Dry");
        c.complete();
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static boolean use(ServerPlayerEntity player, BlockPos target, ItemStack stack) {
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(target), Direction.UP, target.down(), false);
        return stack.useOnBlock(new ItemUsageContext(player.getServerWorld(), player, Hand.MAIN_HAND, stack, hit))
                .isAccepted();
    }

    /** Run in the disposable client trial above the terrain, within one server tick. */
    public static void dry(ServerPlayerEntity player, BlockPos origin) {
        var w = player.getServerWorld();
        check(w.getRegistryKey() == AlkimiCraft.WORLD_KEY, "Wrong world for soil absorption");
        var sand = origin.east(2);
        var ash = origin.west(2);
        var reed = origin.north(2);
        var open = reed.east(2);
        var rock = origin.south(2);
        var area = BlockPos.iterate(origin.add(-2, -3, -3), origin.add(2, 2, 2));
        for (var p : area) check(w.isAir(p), "Expected open sky for water trial at " + p);
        try {
            for (var p : List.of(origin, sand, ash, reed, open, rock)) {
                w.setBlockState(p.down(3), Blocks.SAND.getDefaultState());
                w.setBlockState(p.down(2), BlockInit.ASH_BLOCK.getDefaultState());
                w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
            }
            var water = (BucketItem) Items.WATER_BUCKET;
            var waste = (BucketItem) ItemInit.SEWAGE_WOODEN_BUCKET;
            check(water.placeFluid(player, w, sand, null) && SurfaceWater.volume(w.getBlockState(sand)) == 8
                    && !water.placeFluid(null, w, sand, null), "Two pours stacked on dry sand");
            SoilTrial.settle(w);
            check(w.isAir(sand) && SoilMoisture.at(w, sand.down()) == 3 && SoilMoisture.at(w, sand.down(2)) == 5
                    && SoilMoisture.at(w, sand.down(3)) == 0, "Sand and ash did not store one bucket");
            check(water.placeFluid(null, w, sand, null) && SurfaceWater.volume(w.getBlockState(sand)) == 8,
                    "Second bucket did not pool on saturated sand");
            SoilTrial.settle(w);
            check(((FluidDrainable) Blocks.WATER).tryDrainFluid(player, w, sand, w.getBlockState(sand)).isOf(Items.WATER_BUCKET)
                    && w.isAir(sand) && SoilMoisture.at(w, sand.down()) == 3, "Full pool was not recoverable");
            w.setBlockState(ash.down(), BlockInit.ASH_BLOCK.getDefaultState());
            check(waste.placeFluid(null, w, ash, null) && SurfaceWater.volume(w.getBlockState(ash)) == -8,
                    "Dry ash refused sewage");
            SoilTrial.settle(w);
            check(SoilMoisture.at(w, ash.down()) == -5 && SoilMoisture.at(w, ash.down(2)) == 0
                    && SurfaceWater.volume(w.getBlockState(ash)) == -3
                    && !water.placeFluid(player, w, ash, null), "Wet ash leaked or accepted another bucket");
            w.setBlockState(rock.down(), Blocks.STONE.getDefaultState());
            check(water.placeFluid(player, w, rock, null) && w.getFluidState(rock).isOf(Fluids.WATER),
                    "Solid stone absorbed water");

            for (var p : List.of(open, reed)) w.setBlockState(p.down(2), BlockInit.DESERT_POPLAR_PLANKS.getDefaultState());
            check(waste.placeFluid(player, w, open, null) && w.getBlockState(open).isOf(BlockInit.TOXIC_SEWAGE),
                    "Exposed sand held a free source");
            SoilTrial.settle(w);
            check(SoilMoisture.at(w, open.down()) == -3 && SoilMoisture.at(w, open.down(3)) == 0
                    && SurfaceWater.volume(w.getBlockState(open)) == -5,
                    "Sewage crossed the planks under exposed sand");
            for (var dir : Direction.Type.HORIZONTAL) w.setBlockState(reed.offset(dir), Blocks.STONE.getDefaultState());
            check(waste.placeFluid(player, w, reed, null) && w.getFluidState(reed).isOf(FluidInit.TOXIC_SEWAGE_STILL),
                    "Thin sand over planks lost the first bucket");
            check(use(player, reed, ItemInit.REED_SEEDS.getDefaultStack())
                    && w.getBlockState(reed).isOf(BlockInit.BLOCK_REED), "Cannot sow on lined sand");
            for (int i = 0; i < 3; i++) BlockInit.BLOCK_REED.scheduledTick(w.getBlockState(reed), w, reed, w.random);
            check(w.getFluidState(reed).isOf(Fluids.WATER), "Reeds failed to purify the pool");

            for (var dir : Direction.Type.HORIZONTAL) w.setBlockState(origin.offset(dir), Blocks.STONE.getDefaultState());
            var drops = new ItemStack(ItemInit.DEWDROP, 8);
            check(use(player, origin, drops) && SurfaceWater.volume(w.getBlockState(origin)) == 8
                    && !use(player, origin, drops),
                    "Dew stacked on a pending pour");
            check(drops.getCount() == (player.isCreative() ? 8 : 4), "Wrong dew cost");
            SoilTrial.settle(w);
            check(w.isAir(origin) && SoilMoisture.at(w, origin.down()) == 3
                    && SoilMoisture.at(w, origin.down(2)) == 5, "Dew did not soak into dry sand");
            check(use(player, origin, drops) && SurfaceWater.volume(w.getBlockState(origin)) == 8,
                    "Second dose of dew did not pool");
            LoggerFactory.getLogger("WaterBasinTrial").info("SOIL_POUR_PASS sand, ash, stone, reeds and dew");
        } finally {
            for (var p : area) if (!w.isAir(p)) w.setBlockState(p, Blocks.AIR.getDefaultState());
        }
    }
}
