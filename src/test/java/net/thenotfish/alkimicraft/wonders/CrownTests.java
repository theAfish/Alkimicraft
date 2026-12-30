package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.registry.Registries;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.blocks.Burial;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.weather.AshWind;

import java.util.HashSet;
import java.util.Set;

import static net.thenotfish.alkimicraft.wonders.AshWonders.*;
import static net.thenotfish.alkimicraft.wonders.PioneerCrown.*;
import static net.thenotfish.alkimicraft.wonders.WonderGrowth.STEPS;

/** Exercise the real crown and loot state, supplying controlled air in the flat GameTest world. */
public final class CrownTests implements FabricGameTest {
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;

    private static BlockState reload(BlockState state) {
        return NbtHelper.toBlockState(Registries.BLOCK.getReadOnlyWrapper(), NbtHelper.fromBlockState(state));
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void treeKeepsItsAshAndReadsLegacyVeins(TestContext c) {
        var w = c.getWorld();
        var site = c.getAbsolutePos(new BlockPos(2, 4, 2));
        var soil = site.down();
        var vein = soil.down();
        w.setBlockState(vein.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(vein, BlockInit.ASH_BLOCK.getDefaultState());
        w.setBlockState(soil, BlockInit.ASH_BLOCK.getDefaultState());
        w.setBlockState(site, TREE.getDefaultState());
        WonderGrowth.grow(w, site, false, 0);
        var first = reload(w.getBlockState(soil));
        c.assertTrue(first.isOf(ROOT) && Burial.of(first) == Burial.ASH && first.isFullCube(w, soil)
                && loose(w.getBlockState(vein)), "First growth lost the ash collar or skipped a step");
        WonderGrowth.grow(w, site, false, 1);
        var second = reload(w.getBlockState(vein));
        c.assertTrue(second.isOf(ROOT) && Burial.of(second) == Burial.ASH && second.isFullCube(w, vein),
                "Root growth hollowed out the ash below the collar");
        c.assertTrue(first.getOpacity(w, soil) == w.getMaxLightLevel() && second.getOpacity(w, vein) == w.getMaxLightLevel(),
                "Buried roots leaked skylight");
        w.removeBlock(site, false);
        c.assertTrue(w.getBlockState(soil).isFullCube(w, soil), "Harvesting the crown stripped the soil");

        // Construct both historical formats without retaining any new properties.
        var tag = NbtHelper.fromBlockState(first);
        var props = new NbtCompound();
        props.putString("axis", "y");
        tag.put("Properties", props);
        var registry = Registries.BLOCK.getReadOnlyWrapper();
        for (boolean ash : new boolean[]{true, false}) {
            props.putString("in_ash", Boolean.toString(ash));
            var decoded = NbtHelper.toBlockState(registry, tag);
            c.assertTrue(Burial.of(decoded) == (ash ? Burial.ASH : Burial.NONE), "Lost legacy in_ash=" + ash);
        }
        props.remove("in_ash");
        var old = NbtHelper.toBlockState(registry, tag);
        w.setBlockState(soil, old);
        c.assertTrue(Burial.of(old) == Burial.NONE && !old.isFullCube(w, soil), "Legacy strand filled in");
        w.setBlockState(site, TREE.getDefaultState());
        c.assertTrue(old.isFullCube(w, soil), "Missing ash under a legacy crown");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void emptyHandHarvestSurvivesReloadAndCannotDoublePay(TestContext c) {
        var w = c.getWorld();
        var local = new BlockPos(2, 2, 2);
        var p = c.getAbsolutePos(local);
        for (var plant : new PioneerCrown[]{ORGAN, TREE}) {
            var player = c.createMockPlayer(GameMode.SURVIVAL);
            var inv = player.getInventory();
            inv.selectedSlot = 8; // Keep the hand empty when the first seeds enter slot zero.
            var seed = plant == ORGAN ? ORGAN_SEED : TREE_SEED;
            w.setBlockState(p.down(), (plant == ORGAN ? CHANNEL : ROOT).getDefaultState());
            var sprout = plant.getDefaultState();
            var ripe = at(sprout, STEPS);
            var dead = ripe.with(WET, 4);
            for (var state : new BlockState[]{sprout, dead, ripe}) {
                w.setBlockState(p, state);
                var loot = Block.getDroppedStacks(state, w, p, null, player, ItemStack.EMPTY);
                int count = state == ripe ? 2 : state == sprout ? 1 : 0;
                c.assertTrue(count == 0 ? loot.isEmpty() :
                        loot.size() == 1 && loot.getFirst().isOf(seed) && loot.getFirst().getCount() == count,
                        "Wrong seed loot for " + state);
                c.useBlock(local, player);
                c.assertTrue(inv.count(seed) == (state == ripe ? 2 : 0), "Wrong harvest for " + state);
            }
            var picked = reload(w.getBlockState(p));
            c.assertTrue(steps(picked) == STEPS + 1 && player.getMainHandStack().isEmpty(), "Harvest did not persist");
            w.setBlockState(p, picked);
            c.useBlock(local, player);
            c.assertTrue(inv.count(seed) == 2 && Block.getDroppedStacks(w.getBlockState(p), w, p,
                    null, player, ItemStack.EMPTY).isEmpty(), "Harvested twice or dropped extra seeds");
        }
        c.complete();
    }

    private static BlockPos bed(ServerWorld w, PioneerCrown plant, int x) {
        var p = new BlockPos(x + 8, 96, 384 + 8);
        // Only one chunk of substrate. Missing space on the edges must not stop the crown.
        for (var q : BlockPos.iterate(p.add(-7, -7, -7), p.add(7, -1, 7))) {
            var block = q.getY() == p.getY() - 7 ? Blocks.STONE : BlockInit.ASH_BLOCK;
            w.setBlockState(q, block.getDefaultState(), FLAGS);
        }
        w.setBlockState(p, plant.getDefaultState(), FLAGS);
        return p;
    }

    private static Set<BlockPos> bound(ServerWorld w, BlockPos p) {
        var positions = new HashSet<BlockPos>();
        for (var q : BlockPos.iterate(p.add(-7, -6, -7), p.add(7, -1, 7)))
            if (w.getBlockState(q).isOf(BOUND)) positions.add(q.toImmutable());
        return positions;
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void desertMaturityThenSustainedWetDeathLeavesBoundAsh(TestContext c) {
        var w = c.getWorld();
        for (var plant : new PioneerCrown[]{ORGAN, TREE}) {
            var p = bed(w, plant, plant == ORGAN ? 288 : 336);
            for (int i = 1; i <= STEPS; i++) {
                plant.advance(w, p, w.getBlockState(p), 0, 1);
                c.assertTrue(steps(w.getBlockState(p)) == i, "Dry growth stalled at " + i);
            }
            var before = bound(w, p);
            c.assertTrue(!before.isEmpty(), "Dry plant failed to bind ash");
            for (int i = 1; i <= 4; i++) {
                plant.advance(w, p, w.getBlockState(p), .95f, .4f);
                c.assertTrue(w.getBlockState(p).get(WET) == i, "Incorrect wet stress");
            }
            for (int i = 0; i <= STEPS && w.getBlockState(p).isOf(plant); i++)
                plant.advance(w, p, w.getBlockState(p), 0, .4f);
            c.assertTrue(w.isAir(p) && before.equals(bound(w, p)), "Wet death failed or destroyed bound ash");
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void shelteredCrownResumesAfterSaveAndCutLeavesBoundAsh(TestContext c) {
        var w = c.getWorld();
        for (var plant : new PioneerCrown[]{ORGAN, TREE}) {
            var p = bed(w, plant, plant == ORGAN ? 384 : 432);
            for (int i = 0; i < 31; i++) plant.advance(w, p, w.getBlockState(p), .1f, .2f);
            w.setBlockState(p.up(2), Blocks.GLASS.getDefaultState());
            plant.advance(w, p, w.getBlockState(p), .1f, .2f);
            plant.advance(w, p, w.getBlockState(p), 1, .2f);
            var saved = reload(w.getBlockState(p));
            c.assertTrue(steps(saved) == 31 && saved.get(WET) == 1, "Lost growth or damp state under cover");
            w.setBlockState(p, saved);
            w.removeBlock(p.up(2), false);
            plant.advance(w, p, saved, .1f, .2f);
            var resumed = w.getBlockState(p);
            c.assertTrue(steps(resumed) == 32 && resumed.get(WET) == 0, "Failed to resume at age boundary");
            var before = bound(w, p);
            w.breakBlock(p.down(), false);
            for (int i = 0; i <= STEPS && w.getBlockState(p).isOf(plant); i++)
                plant.advance(w, p, w.getBlockState(p), .1f, .2f);
            c.assertTrue(w.isAir(p) && !before.isEmpty() && before.equals(bound(w, p)), "Cut lost bound ash");
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void windTransfersOnlySurfaceAshWithoutDuplication(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(488, 96, 392);
        var east = new AshWind.Weather(0, 1, 1);
        // Recreate the first random probe. No other source column contains ash.
        var rng = Random.create(79);
        var from = p.add(rng.nextInt(15) - 7, -1, rng.nextInt(15) - 7);
        var to = from.east(10 + rng.nextInt(6)).up();
        var ash = BlockInit.ASH_BLOCK.getDefaultState();
        // A previous run may have left the transferred block in the receiving cell.
        w.setBlockState(to, Blocks.AIR.getDefaultState(), FLAGS);
        w.setBlockState(from.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(to.down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(to.down(), ash);
        // Thin piles move through brush barriers, independently of whole-block tree erosion.
        for (var fixed : new BlockState[]{BOUND.getDefaultState(), ash.with(AshBlock.CLEANED, 1),
                BlockInit.LOOSE_ASH.getDefaultState()}) {
            w.setBlockState(from, fixed);
            drift(w, p, east, Random.create(79));
            c.assertTrue(w.getBlockState(from).equals(fixed) && w.isAir(to), "Eroded worked material");
        }
        w.setBlockState(from, ash);
        drift(w, p, east, Random.create(79));
        c.assertTrue(w.isAir(from) && w.getBlockState(to).equals(ash) && w.getBlockState(to.down()).equals(ash),
                "Wind should relocate exactly one block onto the bank");
        // A loose layer above a vein can drift. The exposed vein and its own cover stay put.
        for (var block : new Block[]{ROOT, CHANNEL}) {
            for (var state : block.getStateManager().getStates()) {
                w.setBlockState(from.down(), state, FLAGS);
                if (Burial.of(state) == Burial.ASH) {
                    w.setBlockState(to, Blocks.AIR.getDefaultState(), FLAGS);
                    w.setBlockState(from, ash, FLAGS);
                    drift(w, p, east, Random.create(79));
                    c.assertTrue(w.isAir(from) && w.getBlockState(to) == ash && w.getBlockState(from.down()) == state,
                            "Wind must move only the loose ash above " + state);
                }
                w.setBlockState(to, Blocks.AIR.getDefaultState(), FLAGS);
                drift(w, p, east, Random.create(79));
                c.assertTrue(w.getBlockState(from.down()) == state && w.isAir(to) && w.getBlockState(to.down()) == ash,
                        "Wind eroded a vein or duplicated its cover " + state);
            }
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void previewSiteClearsExistingBuildingsOrRefuses(TestContext c) {
        var w = c.getWorld();
        var origin = new BlockPos(552, 96, 392);
        for (int x = -2; x <= 2; x++)
            for (int z = -2; z <= 2; z++) w.getChunk((origin.getX() >> 4) + x, (origin.getZ() >> 4) + z);
        var ceiling = origin.withY(w.getTopY() - 4);
        w.setBlockState(ceiling, Blocks.AIR.getDefaultState(), FLAGS);
        var tower = origin.add(17, 64, -15);
        w.setBlockState(tower, Blocks.STONE_BRICKS.getDefaultState());
        var site = WonderCommand.skySite(w, origin);
        c.assertTrue(site != null && site.getY() - 23 > tower.getY(), "Preview intersects existing building");
        w.setBlockState(ceiling, Blocks.GLASS.getDefaultState());
        c.assertTrue(WonderCommand.skySite(w, origin) == null && w.getBlockState(ceiling).isOf(Blocks.GLASS)
                && w.getBlockState(tower).isOf(Blocks.STONE_BRICKS), "Unsafe preview accepted or modified terrain");
        c.complete();
    }
}
