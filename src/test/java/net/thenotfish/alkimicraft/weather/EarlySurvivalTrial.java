package net.thenotfish.alkimicraft.weather;

import java.util.Collections;
import java.util.Set;
import net.minecraft.block.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.nbt.NbtHelper;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.Registries;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.ChunkStatus;
import net.minecraft.world.chunk.ProtoChunk;
import net.minecraft.world.chunk.UpgradeData;
import net.minecraft.registry.RegistryKeys;
import net.thenotfish.alkimicraft.blocks.*;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.PlantGuide;
import net.thenotfish.alkimicraft.items.FirePlough;
import net.minecraft.state.property.Properties;
import net.thenotfish.alkimicraft.structures.AshLandforms;
import org.slf4j.LoggerFactory;

final class EarlySurvivalTrial {
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("EarlySurvival");
    private static final AshWind.Weather GALE = new AshWind.Weather(0, .4f, 1);
    private static final AshWind.Weather NORMAL = new AshWind.Weather(0, .55f, 0);

    private static BlockHitResult hit(BlockPos p) {
        return new BlockHitResult(Vec3d.ofBottomCenter(p.up()), Direction.UP, p, false);
    }

    private static boolean use(PlayerEntity player, BlockPos p) {
        return player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit(p))).isAccepted();
    }

    static void gravity(TestContext c) {
        var w = c.getWorld();
        var base = c.getAbsolutePos(new BlockPos(2, 9, 2));
        var ash = BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, 2);
        var loose = BlockInit.LOOSE_ASH.getDefaultState();
        for (int i = 0; i <= 3; i++) {
            var bottom = base.east(i);
            for (int y = 1; y <= 8; y++) w.removeBlock(bottom.up(y), false);
            w.setBlockState(bottom, Blocks.STONE.getDefaultState());
            w.setBlockState(bottom.up(4), Blocks.STONE.getDefaultState());
            w.setBlockState(bottom.up(5), i == 1 ? loose : ash);
            if (i == 3) w.setBlockState(bottom.up(6), BlockInit.BRUSH_BARRIER.getDefaultState());
            if (i < 2 || i == 3) w.breakBlock(bottom.up(4), false);
        }
        // Simulate a pre-update suspended column without any neighbor callbacks.
        var legacy = base.east(2).up(4);
        var chunk = w.getChunk(legacy);
        chunk.getSection(chunk.getSectionIndex(legacy.getY())).setBlockState(legacy.getX() & 15,
                legacy.getY() & 15, legacy.getZ() & 15, Blocks.AIR.getDefaultState());
        int found = SettlingAsh.survey(w, chunk, ((legacy.getZ() & 15) >> 2) * 64);
        c.assertTrue(found >= 1, "No old floating column detected");
        c.runAtTick(70, () -> {
            for (int i = 0; i <= 3; i++) {
                var p = base.east(i);
                c.assertTrue(w.getBlockState(p.up()) == (i == 1 ? loose : ash) && w.isAir(p.up(5))
                        && w.isAir(p.up(6)), "Bad landing " + i + " " + w.getBlockState(p.up()) + " " + w.getBlockState(p.up(5)));
            }
            var key = Registries.BLOCK.getReadOnlyWrapper();
            c.assertTrue(NbtHelper.toBlockState(key, NbtHelper.fromBlockState(ash)) == ash, "Cleanup state lost");
            var player = c.createMockPlayer(GameMode.SURVIVAL);
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.BRUSH_BARRIER.getDefaultStack());
            c.assertTrue(use(player, base.up()), "Grid on landed ash");
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.CINDERMOSS.getDefaultStack());
            c.assertTrue(use(player, base.up()) && BrushBarrier.planted(w.getBlockState(base.up(2))), "Moss on landed ash");
            w.breakBlock(base, false);
            LOG.info("EARLY_FALL scheduled 4/4 clean=2 loose=1 legacy={} supported grid+sow OK", found);
            c.complete();
        });
    }

    static void sectionEdges(TestContext c) {
        var world = c.getWorld();
        // The test server can reuse a world across runs. Work on a fresh
        // section palette so stale upper layers cannot affect the survey.
        var chunk = new ProtoChunk(new ChunkPos(c.getAbsolutePos(BlockPos.ORIGIN)), UpgradeData.NO_UPGRADE_DATA,
                world, world.getRegistryManager().get(RegistryKeys.BIOME), null);
        chunk.setStatus(ChunkStatus.NOISE);
        var floor = chunk.getSection(chunk.getSectionIndex(95));
        var layer = chunk.getSection(chunk.getSectionIndex(96));
        var ash = BlockInit.ASH_BLOCK.getDefaultState();
        var cleaned = ash.with(AshBlock.CLEANED, 2);
        var loose = BlockInit.LOOSE_ASH.getDefaultState();
        // Direct section writes simulate old saves without scheduling neighbor updates.
        // Each scan slice has one gap, one partial support and two stable columns.
        for (int start = 0; start < 256; start += 64) {
            int z = (start >> 4) + 3;
            for (int x = 12; x < 16; x++) {
                var support = switch (x) {
                    case 12 -> Blocks.AIR;
                    case 13 -> BlockInit.STONE_PILE;
                    case 14 -> BlockInit.ASH_BLOCK;
                    default -> Blocks.STONE;
                };
                floor.setBlockState(x, 14, z, Blocks.STONE.getDefaultState());
                floor.setBlockState(x, 15, z, support.getDefaultState());
                layer.setBlockState(x, 0, z, ash);
                layer.setBlockState(x, 1, z, cleaned);
                layer.setBlockState(x, 2, z, loose);
            }
            c.assertTrue(SettlingAsh.survey(world, chunk, start) == 2, "Wrong support in slice " + start);
            // Solid ash above a loose layer has only partial support.
            for (int x = 12; x < 16; x++) layer.setBlockState(x, 3, z, ash);
            c.assertTrue(SettlingAsh.survey(world, chunk, start) == 6, "Missed loose support in slice " + start);
        }
        c.complete();
    }

    static void collapse(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(1, 18, 1));
        var ash = BlockInit.ASH_BLOCK.getDefaultState();
        var loose = BlockInit.LOOSE_ASH.getDefaultState();
        var sites = new java.util.ArrayList<BlockPos>();
        for (int i = 0; i < 25; i++) {
            var q = p.add(i % 5, 0, i / 5);
            sites.add(q);
            w.setBlockState(q, Blocks.STONE.getDefaultState());
            for (int j = 1; j < 9; j++) w.removeBlock(q.up(j), false);
            w.setBlockState(q.up(5), ash);
            w.setBlockState(q.up(6), ash.with(AshBlock.CLEANED, 3));
            w.setBlockState(q.up(7), loose);
        }
        // Same scheduler callback, forced simultaneous demand beyond this tick's cap.
        for (var q : sites) ash.scheduledTick(w, q.up(5), w.random);
        long first = sites.stream().filter(q -> w.isAir(q.up(5))).count();
        c.assertTrue(first <= SettlingAsh.FALL_LIMIT, "Unbounded simultaneous collapse");
        c.runAtTick(150, () -> {
            for (var q : sites)
                c.assertTrue(w.getBlockState(q.up()) == ash && w.getBlockState(q.up(2)) == ash.with(AshBlock.CLEANED, 3)
                        && w.getBlockState(q.up(3)) == loose && w.isAir(q.up(4)) && w.isAir(q.up(5))
                        && w.isAir(q.up(6)) && w.isAir(q.up(7)), "Column loss at " + q + " " + w.getBlockState(q.up())
                        + " " + w.getBlockState(q.up(2)) + " " + w.getBlockState(q.up(3)));
            LOG.info("EARLY_COLLAPSE 25x3 layers, first tick {} starts, 75/75 retained", first);
            c.complete();
        });
    }

    static void finance(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 20, 2));
        int dust = 0, sticks = 0, stones = 0;
        for (int i = 0; i < 4096; i++) {
            for (var s : Block.getDroppedStacks(BlockInit.ASH_BLOCK.getDefaultState(), w, p, null)) {
                if (s.isEmpty()) continue;
                if (s.isOf(ItemInit.PEBBLE)) stones += s.getCount();
                else if (s.isOf(Items.STICK)) sticks += s.getCount();
                else if (s.isOf(ItemInit.PLANT_ASH)) dust += s.getCount();
                else c.assertTrue(false, "Unexpected ash drop " + s);
            }
        }
        c.assertTrue(dust > 7700 && dust < 8750 && sticks > 1880 && sticks < 2220
                && stones > 880 && stones < 1170, "Unexpected ash yield");
        var input = CraftingRecipeInput.create(3, 3, Collections.nCopies(9, ItemInit.PEBBLE.getDefaultStack()));
        c.assertTrue(w.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, w).isEmpty(), "Stone shortcut");
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.PEBBLE, 4));
        for (int n = 1; n <= 3; n++) {
            c.assertTrue(use(player, n == 1 ? p.down() : p), "Cannot place course " + n);
            var s = w.getBlockState(p);
            c.assertTrue(s.get(StonePile.COURSES) == n && player.getMainHandStack().getCount() == 4 - n, "Stone cost");
            var drops = Block.getDroppedStacks(s, w, p, null);
            c.assertTrue(drops.size() == 1 && drops.getFirst().isOf(ItemInit.PEBBLE)
                    && drops.getFirst().getCount() == n, "Stone refund " + drops);
        }
        c.assertTrue(!use(player, p) && w.isAir(p.up()) && player.getMainHandStack().getCount() == 1, "Fourth course");
        w.removeBlock(p, false);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.PLANT_ASH, 2));
        c.assertTrue(!use(player, p.down()), "Ash interfered with right-click");
        player.setSneaking(true);
        c.assertTrue(use(player, p.down()) && !use(player, p), "Loose ash placement");
        var pile = Block.getDroppedStacks(w.getBlockState(p), w, p, null);
        c.assertTrue(pile.size() == 1 && pile.getFirst().isOf(ItemInit.PLANT_ASH)
                && pile.getFirst().getCount() == 1 && player.getMainHandStack().getCount() == 1, "Ash reroll");
        LOG.info("EARLY_COST 4096 ash => {} dust {} sticks {} stones, recover 1/2/3, dust 1:1", dust, sticks, stones);
        c.complete();
    }

    static void tinder(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(984, 66, 984);
        for (var q : BlockPos.iterate(p.add(-7,-2,-4),p.add(7,3,4))) {
            var block = q.getY() < p.getY() - 1 ? Blocks.STONE : q.getY() < p.getY() ? BlockInit.ASH_BLOCK : Blocks.AIR;
            w.setBlockState(q,block.getDefaultState());
        }
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        player.setSneaking(true);
        player.setStackInHand(Hand.MAIN_HAND,new ItemStack(Items.STICK,4));
        for (int n = 0; n < 4; n++) Kindling.placeStick(player,w,Hand.MAIN_HAND,hit(n == 0 ? p.down() : p));
        player.setSneaking(false);
        var wood = w.getBlockState(p);
        c.assertTrue(wood.get(Kindling.STICKS) == 4 && player.getMainHandStack().isEmpty(),"Stick cost");
        var tool = new ItemStack(ItemInit.FIRE_PLOUGH, 2);
        player.setStackInHand(Hand.MAIN_HAND,tool);
        var ctx = new ItemUsageContext(player,Hand.MAIN_HAND,hit(p));
        var grid = BlockInit.BRUSH_BARRIER.getDefaultState();
        w.setBlockState(p.east(), grid);
        FirePlough.ignite(ctx, GALE);
        c.assertTrue(w.getBlockState(p) == wood && tool.getCount() == 2, "Wind consumed fire kit");
        w.removeBlock(p.east(),false);
        w.setBlockState(p.west(),grid);
        FirePlough.ignite(ctx, GALE);
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.TIPI_FIRE) && w.getBlockState(p).get(Properties.LIT)
                && tool.getCount() == 1, "Grid failed to protect tinder");
        w.setBlockState(p, wood);
        w.removeBlock(p.west(),false);
        FirePlough.ignite(ctx, NORMAL);
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.TIPI_FIRE) && tool.isEmpty(),"Ordinary wind blocked fire");
        w.setBlockState(p,wood);
        var feet = Vec3d.ofBottomCenter(p);
        w.setBlockState(p.west(),BlockInit.STONE_PILE.getDefaultState());
        float stone = AshStorm.exposure(w,feet,.18f,GALE);
        w.setBlockState(p.west(),BlockInit.ASH_BLOCK.getDefaultState());
        float trench = AshStorm.exposure(w,feet,.18f,GALE);
        c.assertTrue(stone < .72f && trench < .72f,"No free or pebble shelter for fire");
        LOG.info("CAMP_FIRE exposed kept 4+tool; grid=lit normal=lit stone={} trench={}",stone,trench);
        c.complete();
    }

    static void shelter(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(728, 112, 728);
        for (var pos : BlockPos.iterate(p.add(-11,-2,-7), p.add(11,3,7)))
            w.setBlockState(pos, (pos.getY() < p.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState());
        var feet = Vec3d.ofBottomCenter(p);
        float open = AshStorm.exposure(w, feet, 1.8f, GALE);
        w.setBlockState(p.up(2), Blocks.STONE.getDefaultState());
        float roof = AshStorm.exposure(w, feet, 1.8f, GALE);
        w.removeBlock(p.up(2), false);
        var twig = BlockInit.BRUSH_BARRIER.getDefaultState();
        w.setBlockState(p.west(), twig);
        float grid = AshStorm.exposure(w, feet, 1.8f, GALE);
        float gridSoil = AshWind.surfaceExposure(w, p, GALE);
        var shortPile = BlockInit.STONE_PILE.getDefaultState();
        w.setBlockState(p.west(), shortPile);
        float low = AshStorm.exposure(w, feet, 1.8f, GALE);
        var pile = shortPile.with(StonePile.COURSES, 3);
        w.setBlockState(p.west(), pile);
        float high = AshStorm.exposure(w, feet, 1.8f, GALE);
        float soil = AshWind.surfaceExposure(w, p, GALE);
        float reverse = AshStorm.exposure(w, feet, 1.8f, new AshWind.Weather(Math.PI, .4f, 1));
        w.setBlockState(p.west(2), pile);
        c.assertTrue(high == AshStorm.exposure(w, feet, 1.8f, GALE), "Pile stacking");
        w.setBlockState(p.west(), Blocks.STONE.getDefaultState());
        float ditch = AshStorm.exposure(w, feet, 1.8f, GALE);
        w.setBlockState(p.west().up(), Blocks.STONE.getDefaultState());
        float wall = AshStorm.exposure(w, feet, 1.8f, GALE);
        c.assertTrue(open == 1 && roof == 1 && reverse == 1 && grid > .8 && low > .8 && high < .65
                && ditch < .6 && wall < .1 && gridSoil < .6 && soil < .3, "Invalid shelter response");
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        long now = 0;
        for (int i = 0; i < 60; i++) AshStorm.abrade(player, now += 5, NORMAL.storm());
        for (int i = 0; i < 47; i++) AshStorm.abrade(player, now += 5, open);
        for (int i = 0; i < 100; i++) AshStorm.abrade(player, now += 5, high);
        c.assertTrue(player.getHealth() == 20, "Gust/shelter injury");
        for (int i = 0; i < 48; i++) AshStorm.abrade(player, now += 5, roof);
        c.assertTrue(player.getHealth() == 19, "No abrasion " + player.getHealth());
        for (int i = 0; i < 1500; i++) AshStorm.abrade(player, now += 5, open);
        c.assertTrue(player.getHealth() >= 4, "Storm kill");
        var dust = new ItemEntity(w, feet.x, feet.y, feet.z, ItemInit.PLANT_ASH.getDefaultStack());
        dust.setVelocity(Vec3d.ZERO);
        var guide = new ItemEntity(w, feet.x, feet.y, feet.z, ItemInit.PLANT_GUIDE.getDefaultStack());
        c.assertTrue(!AshStorm.push(dust, GALE), "Sheltered item moved");
        w.removeBlock(p.west().up(), false);
        w.removeBlock(p.west(), false);
        w.removeBlock(p.west(2), false);
        c.assertTrue(!AshStorm.push(guide, GALE) && !AshStorm.push(dust, NORMAL)
                && AshStorm.push(dust, GALE) && dust.getVelocity().x > 0, "Item drift");
        int severe = 0;
        for (int i = 0; i < 100; i++) if (AshStorm.severe(i * 18000L)) severe++;
        // Use a real rising front. Start calm and measure until the first dangerous sample.
        long cycle = 0;
        while (cycle < 100 && !AshStorm.severe(cycle * 18000)) cycle++;
        int firstDust = -1, danger = -1;
        for (int tick = 0; tick < 18000; tick += 5) {
            var actual = AshWind.forecast(cycle * 18000 + tick);
            if (actual.storm() > .05f && firstDust < 0) firstDust = tick;
            if (actual.storm() > .8f) { danger = tick; break; }
        }
        c.assertTrue(firstDust > 0 && danger - firstDust >= 260, "Missing ramp before exposure");
        LOG.info("EARLY_FRONT warningTicks={} plus 48 full-load observations", danger - firstDust);
        c.assertTrue(severe > 15 && severe < 85, "No weather diversity");
        LOG.info("EARLY_GALE severe={}/100 open={} roof={} twig={} low={} high={} reverse={} ditch={} wall={} surface twig={} high={} dustV={}",
                severe, open, roof, grid, low, high, reverse, ditch, wall, gridSoil, soil, dust.getVelocity().x);
        c.complete();
    }

    static void sediment(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(776, 112, 776);
        for (var q : BlockPos.iterate(p.add(-7,-2,-3), p.add(7,3,3)))
            w.setBlockState(q, (q.getY() < p.getY()-1 ? Blocks.STONE : q.getY() < p.getY() ? BlockInit.ASH_BLOCK : Blocks.AIR).getDefaultState());
        var climate = new DryClimate();
        var grid = BlockInit.BRUSH_BARRIER.getDefaultState();
        var dust = BlockInit.LOOSE_ASH.getDefaultState();
        var source = p.west(2);
        w.setBlockState(p, grid);
        c.assertTrue(!climate.trap(w, p, GALE), "Free ash");
        w.setBlockState(source, dust);
        c.assertTrue(!climate.trap(w, p, NORMAL), "Calm erosion");
        w.setBlockState(p.east(), BlockInit.EMBERBUD.getDefaultState());
        c.assertTrue(!climate.trap(w, p, GALE) && w.getBlockState(source) == dust, "Buried a plant");
        w.removeBlock(p.east(), false);
        c.assertTrue(climate.trap(w, p, GALE) && w.isAir(source) && w.getBlockState(p.east()) == dust, "Missing drift");
        for (int i = 0; i < 100; i++) c.assertTrue(!climate.trap(w, p, GALE), "Duplicated drift");
        w.removeBlock(p.east(), false);
        c.assertTrue(!climate.trap(w, p, GALE), "Recreated drift");
        LOG.info("EARLY_DRIFT 1->1 after 100 cycles, no crop loss, no respawn");
        c.complete();
    }

    static void forage(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(808, 112, 808);
        var cp = new ChunkPos(p);
        for (int i = -2; i <= 2; i++)
            for (int j = -2; j <= 2; j++) w.getChunk(cp.x + i, cp.z + j);
        // Cover the default flat grass so it cannot supply transpiration to this plot.
        for (var q : BlockPos.iterate(p.add(-32,-2,-32), p.add(32,-2,32))) {
            w.setBlockState(q, Blocks.STONE.getDefaultState(), Block.NOTIFY_LISTENERS);
            w.setBlockState(q.up(), BlockInit.ASH_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var hand = Hand.MAIN_HAND;
        w.removeBlock(p, false);
        var book = ItemInit.PLANT_GUIDE.getDefaultStack();
        player.setStackInHand(hand, book);
        for (var item : new Item[]{ItemInit.SEA_BUCKTHORN_FRUITS, ItemInit.JUJUBE}) {
            var request = new PlantGuide.Take(false, ItemInit.SEEDS.indexOf(item), true);
            request.apply(player);
            request.apply(player);
            c.assertTrue(player.getInventory().count(item) == 10 && PlantGuide.remaining(book, item) == 0, "Starter refill");
        }
        player.setStackInHand(hand, ItemStack.EMPTY);
        for (var item : new Item[]{ItemInit.SEA_BUCKTHORN_FRUITS, ItemInit.JUJUBE}) {
            player.setStackInHand(hand, item.getDefaultStack());
            use(player, p.down());
            c.assertTrue(w.isAir(p), "Fruit planting shortcut on ash " + w.getBlockState(p));
        }
        player.setStackInHand(hand, ItemStack.EMPTY);
        // Keep the harvesting hand empty after the first pickup.
        player.getInventory().selectedSlot = 8;
        var climate = new DryClimate();
        var dry = new DryClimate.Report(32, .06f, 0, 0, 0);
        var damp = new DryClimate.Report(25, .26f, 0, .18f, .1f);
        for (var block : new Block[]{BlockInit.ASH_FUNGUS, BlockInit.CINDER_SPROUT}) {
            var food = block == BlockInit.ASH_FUNGUS ? ItemInit.ASH_CAP : ItemInit.CINDER_LEAF;
            c.assertTrue(!ItemInit.SEEDS.contains(food) && !(food instanceof BlockItem)
                    && food.getDefaultStack().get(DataComponentTypes.FOOD).nutrition() == 1, "Food crop shortcut");
            var ripe = block.getDefaultState();
            w.setBlockState(p, ripe);
            for (int n = 0; n < 24; n++) climate.step(w, Set.of(cp), n * 100, 18000);
            var air = climate.sample(p);
            c.assertTrue(air.ground() == 0 && air.cover() == 0 && air.vapor() == 0
                    && w.getBlockState(p.down()).isOf(BlockInit.ASH_BLOCK), "Free greening " + air);
            c.assertTrue(ripe.onUse(w, player, hit(p)).isAccepted(), "Forage refused");
            ripe.onUse(w, player, hit(p));
            var stub = w.getBlockState(p);
            c.assertTrue(stub.get(AshRelic.SUPPLY) == 1 && Block.getDroppedStacks(stub,w,p,null).isEmpty(), "Double harvest");
            for (int n = 0; n < 80; n++) {
                stub.onUse(w, player, hit(p));
                AshRelic.recover(w, p, stub, dry, 18000, .1f);
                AshRelic.recover(w, p, stub, damp, 6000, .1f);
                AshRelic.recover(w, p, stub, damp, 18000, .9f);
            }
            c.assertTrue(w.getBlockState(p) == stub && player.getInventory().count(food) == 1, "Unlimited food");
            AshRelic.recover(w, p, stub, damp, 18000, .2f);
            var last = w.getBlockState(p);
            c.assertTrue(last.get(AshRelic.SUPPLY) == 0 && last.onUse(w, player, hit(p)).isAccepted(),
                    "Second flush " + last + " hand=" + player.getMainHandStack());
            AshRelic.recover(w, p, stub, damp, 18000, .2f);
            c.assertTrue(player.getInventory().count(food) == 2 && w.isAir(p), "Renewed reserve");
        }
        LOG.info("EARLY_FOOD book 10+10 once, both refuse ash, 1+1 max per niche, no soil/cover/vapor");
        c.complete();
    }

    static void archive(TestContext c) throws java.io.IOException {
        var w = c.getWorld();
        var p = new BlockPos(904, 114, 904);
        var ash = BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, 2);
        var layer = BlockInit.LOOSE_ASH.getDefaultState();
        var pile = BlockInit.STONE_PILE.getDefaultState().with(StonePile.COURSES, 3);
        var spent = BlockInit.ASH_FUNGUS.getDefaultState().with(AshRelic.SUPPLY, 1).with(PlantVitality.STRESS, 3);
        var states = java.util.List.of(layer, pile, spent);
        for (int i = 0; i < states.size(); i++) {
            var q = p.east(i);
            w.setBlockState(q.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(q.down(), ash);
            w.setBlockState(q, states.get(i));
        }
        var read = PlantSurvivalTrial.reload(w, w.getChunk(p));
        for (int i = 0; i < states.size(); i++) {
            var q = p.east(i);
            c.assertTrue(read.getBlockState(q) == states.get(i) && read.getBlockState(q.down()) == ash, "Anvil lost " + q);
        }
        LOG.info("EARLY_ARCHIVE Anvil retained cleaned=2 / loose / courses=3 / picked supply=1 stress=3");
        c.complete();
    }

    static void terrain(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(864, 115, 864);
        var chunk = w.getChunk(p);
        int caps = 0, sprouts = 0, ash = 0;
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            w.setBlockState(p.add(x,-1,z), Blocks.STONE.getDefaultState());
            w.setBlockState(p.add(x,0,z), BlockInit.ASH_BLOCK.getDefaultState());
            w.setBlockState(p.add(x,1,z), (x % 4 == 0 ? Blocks.BASALT : Blocks.AIR).getDefaultState());
        }
        for (int n = 0; n < 512; n++) {
            AshLandforms.scatter(chunk, n * 89071L, Heightmap.Type.WORLD_SURFACE);
            int patches = 0;
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                var q = p.add(x,1,z);
                var s = chunk.getBlockState(q);
                if (s.isAir() || s.isOf(Blocks.BASALT)) continue;
                if (s.isOf(BlockInit.ASH_FUNGUS)) { caps++; patches++; }
                if (s.isOf(BlockInit.CINDER_SPROUT)) { sprouts++; patches++; }
                if (s.isOf(BlockInit.LOOSE_ASH)) ash++;
                c.assertTrue(s.canPlaceAt(w, q), "Floating forage");
                w.removeBlock(q, false);
            }
            c.assertTrue(patches <= 1, "Food clump");
        }
        c.assertTrue(caps > 10 && sprouts > 10 && caps + sprouts < 150 && ash > 1000, "Unexpected scatter");
        long begin = System.nanoTime();
        int floating = 0;
        for (int n = 0; n < 512; n++) floating += SettlingAsh.survey(w, chunk, (n & 3) * 64);
        double millis = (System.nanoTime() - begin) / 512e6;
        c.assertTrue(floating == 0, "Stable surface churned");
        LOG.info("EARLY_TERRAIN 512 seeded slopes cap={} sprout={} dust={} ms/64 columns={} floating={}", caps, sprouts, ash, millis, floating);
        for (long seed : new long[]{491801, 202603, 74119}) sampleSurface(c, seed);
        c.complete();
    }

    private static void sampleSurface(TestContext c, long seed) {
        var w = c.getWorld();
        int raw = 0, layers = 0, food = 0, cavities = 0, sheltered = 0;
        int nearest = Integer.MAX_VALUE;
        for (int k = 0; k < 128; k++) {
            var start = new ChunkPos(k % 16 - 8, k / 16 - 4);
            var proto = new ProtoChunk(start, UpgradeData.NO_UPGRADE_DATA, w,
                    w.getRegistryManager().get(RegistryKeys.BIOME), null);
            proto.setStatus(ChunkStatus.NOISE);
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++)
                proto.setBlockState(start.getBlockPos(x,59,z), Blocks.STONE.getDefaultState(), false);
            AshLandforms.buildSurface(seed, proto, spring -> {});
            for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
                int y = proto.sampleHeightmap(Heightmap.Type.WORLD_SURFACE_WG, x, z);
                var top = proto.getBlockState(start.getBlockPos(x,y,z));
                if (top.isOf(BlockInit.LOOSE_ASH)) layers++;
                if (top.isOf(BlockInit.ASH_BLOCK)) raw++;
                if (top.getBlock() instanceof AshRelic) {
                    food++;
                    var ledge = proto.getBlockState(start.getBlockPos(x-1,y,z));
                    if (ledge.isOf(BlockInit.ASH_BLOCK) || ledge.isOf(Blocks.BASALT) || ledge.isOf(Blocks.BLACKSTONE))
                        sheltered++;
                    nearest = Math.min(nearest, (int)Math.round(Math.hypot(start.getStartX()+x, start.getStartZ()+z)));
                }
                for (int sy = 60; sy <= y; sy++)
                    if (proto.getBlockState(start.getBlockPos(x,sy,z)).isAir()) cavities++;
            }
        }
        LOG.info("CAMP_SEARCH seed={} sheltered={}/{} nearest={} blocks from origin",seed,sheltered,food,nearest);
        c.assertTrue(sheltered * 2 > food && nearest < 90, "No reachable lee pockets");
        LOG.info("EARLY_GENERATOR 128 chunks on y59 raw={} loose={} food={} air gaps={}", raw, layers, food, cavities);
        c.assertTrue(layers > 500 && raw > 18000 && food > 0 && food < 55 && cavities == 0, "Bad worldgen");
    }
}
