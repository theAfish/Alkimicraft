package net.thenotfish.alkimicraft.weather;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.thenotfish.alkimicraft.blocks.Kindling;
import net.minecraft.block.Blocks;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.thenotfish.alkimicraft.blocks.PlumeHarvest;
import net.thenotfish.alkimicraft.blocks.PressBlock;
import net.thenotfish.alkimicraft.items.DewBowl;
import net.thenotfish.alkimicraft.blocks.entities.PressEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.minecraft.world.tick.ChunkTickScheduler;
import net.minecraft.util.math.BlockBox;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.blocks.MatConnections;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.wonders.AshWonders;
import net.thenotfish.alkimicraft.wonders.WindFold;

public final class SuccessionTests implements FabricGameTest {
    @GameTest(templateName = EMPTY_STRUCTURE)
    public void moistureRegimes(TestContext c) { RegimeTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void climateHabitats(TestContext c) { RegimeTrial.backgrounds(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void oldAtmosphere(TestContext c) { RegimeTrial.migration(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void floodedRoots(TestContext c) { RegimeTrial.roots(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void cropStages(TestContext c) { CropGrowthTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void surveyOverlap(TestContext c) { RainFieldTrial.overlap(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void rainFieldSeams(TestContext c) { RainFieldTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void ashSectionEdges(TestContext c) { EarlySurvivalTrial.sectionEdges(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void earlyGravity(TestContext c) { EarlySurvivalTrial.gravity(c); }

    @GameTest(templateName = EMPTY_STRUCTURE, tickLimit = 200)
    public void earlyCollapse(TestContext c) { EarlySurvivalTrial.collapse(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void earlyTerrain(TestContext c) { EarlySurvivalTrial.terrain(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void earlyArchive(TestContext c) throws java.io.IOException { EarlySurvivalTrial.archive(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void earlyFinance(TestContext c) { EarlySurvivalTrial.finance(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void earlyForage(TestContext c) { EarlySurvivalTrial.forage(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void earlyShelter(TestContext c) { EarlySurvivalTrial.shelter(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void galeTinder(TestContext c) { EarlySurvivalTrial.tinder(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void earlySediment(TestContext c) { EarlySurvivalTrial.sediment(c); }

    private static BlockHitResult hit(BlockPos p) {
        return new BlockHitResult(Vec3d.ofBottomCenter(p), Direction.UP, p.down(), false);
    }

    private static void sow(PlayerEntity player, Item seed, BlockPos pos) {
        player.setStackInHand(Hand.MAIN_HAND, seed.getDefaultStack());
        player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit(pos)));
    }

    private static void step(TestContext c, BlockPos pos, int n) {
        var world = c.getWorld();
        for (int i = 0; i < n; i++) world.getBlockState(pos).scheduledTick(world, pos, world.random);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void buckthornContact(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        for (int age = 0; age <= 5; age++) {
            var state = BlockInit.SEA_BUCKTHORN.getDefaultState().with(Properties.AGE_5, age);
            w.setBlockState(p, state);
            var pig = new net.minecraft.entity.passive.PigEntity(net.minecraft.entity.EntityType.PIG, w);
            pig.setPosition(Vec3d.ofBottomCenter(p));
            pig.lastRenderX = pig.getX();
            pig.lastRenderZ = pig.getZ();
            float health = pig.getHealth();
            state.onEntityCollision(w, p, pig);
            c.assertTrue(pig.getHealth() == health, "Stationary contact hurt at " + age);
            pig.lastRenderX -= .05;
            state.onEntityCollision(w, p, pig);
            double x = pig.getX();
            pig.move(net.minecraft.entity.MovementType.SELF, new Vec3d(.1, 0, 0));
            double travel = pig.getX() - x;
            c.assertTrue(health - pig.getHealth() == (age < 3 ? 0 : 1), "Wrong thorn damage at " + age);
            c.assertTrue(Math.abs(travel - (age < 3 ? .1 : .08)) < 1e-6, "Wrong drag at " + age + ": " + travel);
            org.slf4j.LoggerFactory.getLogger("Buckthorn").info("THORNS age={} damage={} travel={}", age, health - pig.getHealth(), travel);
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void plantSelection(TestContext c) {
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        checkSelection(c, p, BlockInit.EMBERBUD, 4, 6, 8, 11);
        checkSelection(c, p, BlockInit.PLUMEGRASS, 4, 7, 12, 15);
        checkSelection(c, p, BlockInit.OCHRE_ROSETTE, 3, 5, 8, 13);
        checkSelection(c, p, BlockInit.FROSTBELL, 3, 6, 10, 15);
        checkSelection(c, p, BlockInit.GLASSWORT, 5, 8, 11, 14);
        checkSelection(c, p, BlockInit.RESURRECTION_GRASS, 5, 6, 10, 14);
        checkSelection(c, p, BlockInit.ARTEMISIA_ARENARIA, 1, 4, 4, 10, 10, 14, 15, 15);
        checkSelection(c, p, BlockInit.FERTILE_BEANS, 1, 4, 4, 10, 10, 15, 15, 15);
        checkSelection(c, p, BlockInit.SEA_BUCKTHORN, 1, 4, 10, 15, 15, 15);
        checkSelection(c, p, BlockInit.IRON_ROOT_GRASS, 1, 4, 7, 9, 12, 13, 13, 13);
        checkSelection(c, p, BlockInit.COPPER_ELSHOLTZIA, 1, 5, 5, 5, 9, 9, 9, 15);
        checkSelection(c, p, BlockInit.DESERT_POPLAR_SAPLING, 1, 4, 4, 9, 9, 16, 16, 16);
        checkSelection(c, p, BlockInit.STAR_LAUREL_SEEDLING, 1, 4, 4, 9, 9, 9, 10, 10);
        checkSelection(c, p, BlockInit.SNOW_LANTERN_PLANT, 14);
        checkSelection(c, p, BlockInit.BLOCK_REED, 16);
        c.complete();
    }

    private static void checkSelection(TestContext c, BlockPos p, Block plant, int... heights) {
        var w = c.getWorld();
        for (int age = 0; age < heights.length; age++) {
            var state = plant.getDefaultState();
            state = switch (heights.length) {
                case 4 -> state.with(Properties.AGE_3, age);
                case 6 -> state.with(Properties.AGE_5, age);
                case 8 -> state.with(Properties.AGE_7, age);
                default -> state;
            };
            var shape = state.getOutlineShape(w, p);
            c.assertTrue(state.getCollisionShape(w, p).isEmpty(), "Plant blocked movement " + state);
            c.assertTrue(shape.getMax(Direction.Axis.Y) * 16 == heights[age], "Wrong height " + state);
            c.assertTrue(shape.getMin(Direction.Axis.X) > 0, "Overwide outline " + state);
            var top = Vec3d.ofBottomCenter(p).add(0, 1.25, 0);
            c.assertTrue(shape.raycast(top, top.add(0, -1.5, 0), p) != null, "Missed centre " + state);
            c.assertTrue(shape.raycast(top.add(.48, 0, .48), top.add(.48, -1.5, .48), p) == null,
                    "Invisible corner intercepted click " + state);
        }
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void matEdges(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        for (var face : Direction.values()) {
            var state = BlockInit.ROCK_LICHEN.getDefaultState().with(Properties.FACING, face);
            var u = MatConnections.uAxis(face);
            var v = MatConnections.vAxis(face);
            var right = p.offset(u);
            var bottom = p.offset(v);
            var diagonal = right.offset(v);
            for (var cell : new BlockPos[]{p, right, bottom, diagonal})
                w.setBlockState(cell.offset(face.getOpposite()), Blocks.STONE.getDefaultState());
            w.setBlockState(p, state);
            var solo = state.getOutlineShape(w, p);
            c.assertTrue(solo.getMax(u.getAxis()) < 1 && solo.getMax(v.getAxis()) < 1, "Single lichen too large");
            var normal = face.getAxis();
            c.assertTrue(solo.getMax(normal) - solo.getMin(normal) < 1 / 16d, "Lichen not flush");
            c.assertTrue(face.getDirection() == Direction.AxisDirection.POSITIVE
                    ? solo.getMin(normal) == 0 : solo.getMax(normal) == 1, "Lichen on wrong side " + face);
            c.assertTrue(state.getCollisionShape(w, p).isEmpty(), "Lichen blocked movement");
            w.setBlockState(diagonal, state);
            c.assertTrue(MatConnections.read(w, p, state) == 0, "Diagonal-only join " + face);
            w.setBlockState(right, state.with(Properties.AGE_3, 3));
            int links = MatConnections.read(w, p, state);
            c.assertTrue(links == 8 && MatConnections.tile(links, 1) == 5, "Join to mature neighbor " + face);
            c.assertTrue((MatConnections.read(w, right, w.getBlockState(right)) & 7) == 1, "Asymmetric seam");
            c.assertTrue(state.getOutlineShape(w, p).getMax(u.getAxis()) == 1, "Short outline " + face);
            w.setBlockState(bottom, state);
            c.assertTrue(MatConnections.tile(MatConnections.read(w, p, state), 3) == 6, "Young runners hid the rock");
            state = state.with(Properties.AGE_3, 3);
            for (var cell : new BlockPos[]{p, right, bottom, diagonal}) w.setBlockState(cell, state);
            c.assertTrue(MatConnections.tile(MatConnections.read(w, p, state), 3) == MatConnections.FILLED_CORNER,
                    "Missing inner corner " + face);
            w.removeBlock(diagonal, false);
            c.assertTrue(MatConnections.tile(MatConnections.read(w, p, state), 3) == 24, "Missing notch " + face);
            w.removeBlock(bottom, false);
            w.setBlockState(right, state.with(Properties.FACING, face.getOpposite()), Block.FORCE_STATE);
            c.assertTrue(MatConnections.read(w, p, state) == 0, "Connected through a wall");
            for (var cell : new BlockPos[]{p, right, bottom, diagonal}) {
                w.removeBlock(cell, false);
                w.removeBlock(cell.offset(face.getOpposite()), false);
            }
        }
        var moss = BlockInit.CINDERMOSS.getDefaultState();
        w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState());
        w.setBlockState(p.east().down(), Blocks.SAND.getDefaultState());
        w.setBlockState(p, moss);
        w.setBlockState(p.east(), BlockInit.SAND_CRUST.getDefaultState());
        c.assertTrue(MatConnections.read(w, p, moss) == 0, "Mixed species joined");
        w.setBlockState(p.east(), moss);
        c.assertTrue(MatConnections.read(w, p, moss) != 0, "Moss did not join");
        w.removeBlock(p.east(), false);
        c.assertTrue(MatConnections.read(w, p, moss) == 0, "Link survived harvest");
        w.removeBlock(p, false);
        w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        var crust = BlockInit.SAND_CRUST.getDefaultState().with(Properties.AGE_3, 3);
        w.setBlockState(p, crust);
        w.setBlockState(p.east(), crust.with(Properties.AGE_3, 1));
        var seam = Vec3d.ofBottomCenter(p).add(.49, 1, 0);
        var corner = seam.add(0, 0, .49);
        var mat = crust.getOutlineShape(w, p);
        c.assertTrue(crust.getCollisionShape(w, p).isEmpty(), "Crust blocked movement");
        c.assertTrue(MatConnections.tile(MatConnections.read(w, p, crust), 1) == 10, "Wrong width for young crust");
        c.assertTrue(mat.raycast(seam, seam.add(0, -1.5, 0), p) != null, "Missed runner");
        c.assertTrue(mat.raycast(corner, corner.add(0, -1.5, 0), p) == null, "Corner blocked sand");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void climateGrid(TestContext c) {
        for (int x = -65; x <= 65; x++) {
            float sum = 0, squares = 0;
            int first = DryClimate.firstNode(x);
            for (int k = first; k < first + 4; k++) {
                float w = DryClimate.weight(x, k);
                sum += w;
                squares += w * w;
            }
            c.assertTrue(Math.abs(sum - 1) < .00001f, "Air changed over a uniform landscape at " + x);
            c.assertTrue(Math.abs(squares - .375f) < .00001f, "A plant gained weight at a grid boundary");
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void continuity(TestContext c) {
        var bare = SurfaceClimate.ASH;
        var ash = new ClimateHabitat(0, 0, 0, 0);
        var woods = new ClimateHabitat(0, 0, 0, 1);
        var light = bare;
        var sparse = bare;
        var dense = bare;
        var windy = bare;
        var hot = bare;
        float totalRain = 0, exposedRain = 0;
        // Use a mature, layered stand in a favorable lifted air mass.
        for (int i = 0; i < 1800; i++) {
            bare = bare.evolve(0, 0, 0, 0, .35f, 32, .8f, 0, ash, 0, false, 0);
            light = light.evolve(.1f, .01f, 0, 0, .35f, 32, .8f, 0, ash, 0, false, 0);
            sparse = sparse.evolve(.1f, .011f, 0, 0, .35f, 32, .8f, 0, ash, 0, false, 0);
            dense = dense.evolve(.45f, .24f, 0, 0, .35f, 32, .8f, 0, woods, 1, false, 0);
            windy = windy.evolve(.45f, .24f, 0, 0, .94f, 32, .8f, 0, woods, 1, false, 0);
            hot = hot.evolve(.45f, .24f, 0, 1, .35f, 32, .8f, 0, woods, 1, false, 0);
            totalRain += dense.rain();
            exposedRain += windy.rain();
        }
        c.assertTrue(bare.equals(SurfaceClimate.ASH), "Untouched ash made moisture");
        c.assertTrue(light.humidity(18000, 64) > bare.humidity(18000, 64), "First plants had no effect");
        c.assertTrue(sparse.heat() < light.heat() && sparse.vapor() > light.vapor(), "Climate staircase");
        c.assertTrue(dense.heat() < sparse.heat() && dense.heat() < hot.heat(), "Missing shade or lava heat");
        c.assertTrue(totalRain > exposedRain && exposedRain > 0, "No sheltered precipitation advantage");
        c.assertTrue(dense.humidity(18000, 64) >= dense.humidity(6000, 64), "Hotter air gained humidity");
        // Ground moisture and the cleaner sky have longer recession tails than RH.
        for (int i = 0; i < 3600; i++) dense = dense.evolve(0, 0, 0, 0, .45f, 40, 0, 0, ash, 0, false, 0);
        c.assertTrue(dense.equals(SurfaceClimate.ASH), "Removed cover left permanent humidity");
        c.complete();
    }

    // Read the actual scheduled intervals, advancing only this plant. Both runs use
    // the same windless site and world tick. Restore the test server rule immediately.
    private static int advancePlant(TestContext c, BlockPos p) {
        var w = c.getWorld();
        var state = w.getBlockState(p);
        var queue = (ChunkTickScheduler<Block>) w.getWorldChunk(p).getBlockTickScheduler();
        long due = queue.getQueueAsStream().filter(t -> t.pos().equals(p) && t.type() == state.getBlock())
                .findFirst().orElseThrow().triggerTick();
        w.getBlockTickScheduler().clearNextTicks(new BlockBox(p));
        state.scheduledTick(w, p, w.random);
        return Math.toIntExact((due - w.getTime()) / 20);
    }

    private static ItemStack craft(ServerWorld world, int width, int height, Item... items) {
        var input = CraftingRecipeInput.create(width, height, java.util.Arrays.stream(items)
                .map(Item::getDefaultStack).toList());
        var matches = world.getRecipeManager().getAllMatches(RecipeType.CRAFTING, input, world);
        if (matches.size() != 1) throw new AssertionError("Ambiguous craft " + matches.stream().map(m -> m.id()).toList());
        return matches.getFirst().value().craft(input, world.getRegistryManager());
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void woodEquipment(TestContext c) {
        var w = c.getWorld();
        var planks = craft(w, 1, 1, ItemInit.DESERT_POPLAR_LOG);
        c.assertTrue(planks.isOf(ItemInit.DESERT_POPLAR_PLANKS) && planks.getCount() == 4, "Poplar log recipe");
        for (Item wood : new Item[]{planks.getItem(), Items.OAK_PLANKS}) {
            var slab = craft(w, 3, 1, wood, wood, wood).getItem();
            var air = Items.AIR;
            c.assertTrue(craft(w, 3, 2, wood, air, wood, air, wood, air).isOf(Items.BOWL), "Bowl recipe");
            c.assertTrue(craft(w, 3, 3, slab, slab, slab, air, Items.STICK, air, wood, wood, wood)
                    .isOf(ItemInit.PLUME_PRESS), "Press recipe");
            c.assertTrue(craft(w, 3, 3, slab, air, slab, wood, air, wood, air, wood, air)
                    .isOf(ItemInit.WOODEN_BUCKET), "Bucket recipe");
            c.assertTrue(craft(w, 3, 3, wood, air, wood, wood, air, wood, wood, slab, wood)
                    .isOf(ItemInit.WOODEN_BARREL), "Barrel recipe");
        }
        for (var third : new Item[]{Items.AIR, Items.STICK}) {
            var ash = CraftingRecipeInput.create(2, 2, java.util.List.of(Items.STICK.getDefaultStack(),
                    Items.STICK.getDefaultStack(), third.getDefaultStack(), ItemInit.PLANT_ASH.getDefaultStack()));
            c.assertTrue(w.getRecipeManager().getFirstMatch(RecipeType.CRAFTING, ash, w).isEmpty(),
                    "Ash and sticks bypassed woodworking");
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void kindling(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 12, 2));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var hand = Hand.MAIN_HAND;
        var ground = new BlockHitResult(Vec3d.ofBottomCenter(p), Direction.UP, p.down(), false);
        var pile = new BlockHitResult(Vec3d.ofBottomCenter(p).add(0, .125, 0), Direction.UP, p, false);
        var sticks = new ItemStack(Items.STICK, 5);
        var plough = new ItemStack(ItemInit.FIRE_PLOUGH, 2);
        w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState());
        player.setStackInHand(hand, sticks);
        Kindling.placeStick(player, w, hand, ground);
        c.assertTrue(w.isAir(p), "Ordinary right click placed sticks");
        player.setSneaking(true);
        w.setBlockState(p, BlockInit.BRUSH_BARRIER.getDefaultState());
        Kindling.placeStick(player, w, hand, ground);
        c.assertTrue(sticks.getCount() == 5 && w.getBlockState(p).isOf(BlockInit.BRUSH_BARRIER), "Grid overwritten");
        w.removeBlock(p, false);
        for (int i = 1; i <= 4; i++) {
            player.setStackInHand(hand, sticks);
            Kindling.placeStick(player, w, hand, i == 1 ? ground : pile);
            var state = w.getBlockState(p);
            c.assertTrue(state.get(Kindling.STICKS) == i && sticks.getCount() == 5 - i, "Payment mismatch");
            c.assertTrue(Block.getDroppedStacks(state, w, p, null).stream().filter(s -> s.isOf(Items.STICK))
                    .mapToInt(ItemStack::getCount).sum() == i, "Wrong stick recovery " + i);
            if (i < 4) {
                player.setStackInHand(hand, plough);
                plough.useOnBlock(new ItemUsageContext(player, hand, pile));
                c.assertTrue(w.getBlockState(p) == state && plough.getCount() == 2 && w.isAir(p.up()), "Early ignition");
            }
        }
        Kindling.placeStick(player, w, hand, pile);
        c.assertTrue(sticks.getCount() == 1, "Fifth stick consumed");
        player.setSneaking(false);
        player.setStackInHand(hand, plough);
        w.setBlockState(p.up(), Blocks.STONE.getDefaultState());
        plough.useOnBlock(new ItemUsageContext(player, hand, pile));
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.KINDLING) && plough.getCount() == 2, "Blocked ignition");
        w.removeBlock(p.up(), false);
        plough.useOnBlock(new ItemUsageContext(player, hand, pile));
        plough.useOnBlock(new ItemUsageContext(player, hand, pile));
        var fire = w.getBlockState(p);
        c.assertTrue(fire.isOf(BlockInit.TIPI_FIRE) && fire.get(Properties.LIT) && plough.getCount() == 1
                && w.getBlockEntity(p) instanceof net.thenotfish.alkimicraft.blocks.entities.TipiFireEntity, "Fire conversion");
        c.assertTrue(Block.getDroppedStacks(fire, w, p, w.getBlockEntity(p)).stream()
                .mapToInt(ItemStack::getCount).sum() == 4, "Fire created free fuel");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void plantInsideGrid(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(3, 16, 3));
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(p), Direction.UP, p.down(), false);
        var seeds = new Item[]{ItemInit.EMBERBUD, ItemInit.CINDERMOSS, ItemInit.ARTEMISIA_ARENARIA_SEEDS, ItemInit.PLUMEGRASS};
        for (int i = 0; i < seeds.length; i++) {
            var plant = ((net.minecraft.item.BlockItem) seeds[i]).getBlock();
            w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(p.down(), (i < 2 ? BlockInit.ASH_BLOCK : Blocks.SAND).getDefaultState());
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.BRUSH_BARRIER.getDefaultStack());
            player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            var grid = w.getBlockState(p);
            c.assertTrue(grid.isOf(BlockInit.BRUSH_BARRIER), "Missing initial grid");
            player.setStackInHand(Hand.MAIN_HAND, seeds[(i + 2) % 4].getDefaultStack());
            player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            c.assertTrue(w.getBlockState(p) == grid && player.getMainHandStack().getCount() == 1, "Invalid soil accepted");
            player.setStackInHand(Hand.MAIN_HAND, new ItemStack(seeds[i], 2));
            player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            var crop = w.getBlockState(p);
            c.assertTrue(crop.isOf(plant) && player.getMainHandStack().getCount() == 1, "Grid blocked " + seeds[i]);
            var wind = new AshWind.Weather(0, .6f, 0);
            var key = net.thenotfish.alkimicraft.blocks.BrushBarrier.GRID;
            c.assertTrue(crop.get(key) && AshWind.surfaceExposure(w, p, wind) < .5f, "Missing inner shelter");
            c.assertTrue(AshWind.surfaceExposure(w, p.east(), wind) < .5f, "Missing lee shelter");
            player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            c.assertTrue(player.getMainHandStack().getCount() == 1 && w.getBlockState(p) == crop, "Duplicate planting");
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.BRUSH_BARRIER.getDefaultStack());
            player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
            c.assertTrue(!player.getMainHandStack().isEmpty() && w.getBlockState(p) == crop, "Stacked a second grid");
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            var age = i == 2 ? Properties.AGE_7 : Properties.AGE_3;
            for (int tick = 0; tick < 150 && w.getBlockState(p).get(age) < (i == 2 ? 7 : 3); tick++) {
                var live = w.getBlockState(p);
                if (i == 2) live.randomTick(w, p, w.random);
                else live.scheduledTick(w, p, w.random);
            }
            var grown = w.getBlockState(p);
            c.assertTrue(grown.get(key) && grown.get(age) == (i == 2 ? 7 : 3), "Lost grid during growth " + seeds[i]);
            c.assertTrue(Block.getDroppedStacks(grown, w, p, null).stream().filter(v -> v.isOf(ItemInit.BRUSH_BARRIER))
                    .mapToInt(ItemStack::getCount).sum() == 1, "Mining must return one grid");
            if (i == 1) {
                grown.onUse(w, player, new BlockHitResult(p.toCenterPos(), Direction.UP, p, false));
                c.assertTrue(w.getBlockState(p) == grid && w.getBlockState(p.down()).isOf(Blocks.SAND), "Moss harvest");
                w.removeBlock(p, false);
                continue;
            }
            if (i == 2) c.assertTrue(w.getBlockState(p.down()).isOf(BlockInit.LOAMY_SAND), "Loam");
            if (i == 3) {
                var picking = new PlumeHarvest();
                for (int n = 0; n < PlumeHarvest.HAND_TICKS; n++) picking.advance(player, p);
                grown = w.getBlockState(p);
                c.assertTrue(grown.get(key) && grown.get(age) == 2, "Picking removed frame");
                player.getInventory().clear();
            }
            var rim = new BlockHitResult(Vec3d.ofBottomCenter(p).add(.45, .1875, 0), Direction.UP, p, false);
            player.setSneaking(true);
            grown.onUse(w, player, rim);
            player.setSneaking(false);
            c.assertTrue(w.getBlockState(p) == grown.with(key, false)
                    && player.getInventory().count(ItemInit.BRUSH_BARRIER) == 1, "Dismantle damaged crop");
            c.assertTrue(Block.getDroppedStacks(w.getBlockState(p), w, p, null).stream()
                    .noneMatch(v -> v.isOf(ItemInit.BRUSH_BARRIER)), "Duplicate frame");
            player.getInventory().clear();
            w.removeBlock(p, false);
        }
        c.complete();
    }

    private record Exposure(float ground, float grit) {
        static Exposure at(ServerWorld w, BlockPos pos, AshWind.Weather wind) {
            return new Exposure(AshWind.surfaceExposure(w, pos, wind),
                    AshStorm.exposure(w, Vec3d.ofBottomCenter(pos), 1.8f, wind));
        }

        boolean below(Exposure other) { return ground < other.ground && grit < other.grit; }
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sealedRoom(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(1480, 175, 1584);
        var east = new AshWind.Weather(0, .4f, 1);
        int flags = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
        for (var q : BlockPos.iterate(p.add(-14, -1, -8), p.add(8, 3, 8)))
            w.setBlockState(q, (q.getY() < p.getY() ? Blocks.STONE : Blocks.AIR).getDefaultState(), flags);
        var open = Exposure.at(w, p, east);
        c.assertTrue(open.ground() == 1 && open.grit() == 1, "Expected open ground");
        for (var q : BlockPos.iterate(p.add(-8, 3, -8), p.add(8, 3, 8)))
            w.setBlockState(q, Blocks.STONE.getDefaultState(), flags);
        var canopy = Exposure.at(w, p, east);
        c.assertTrue(canopy.ground() == 0 && canopy.grit() > 0, "Roof should stop surface wind but admit lateral grit");

        // The centre is beyond the six-block reach of the local windbreak calculation.
        for (var q : BlockPos.iterate(p.add(-8, 0, -8), p.add(8, 2, 8))) {
            int x = q.getX() - p.getX(), z = q.getZ() - p.getZ();
            if (Math.abs(z) == 8 || x == 8 || (x == -8 && Math.abs(z) > 3))
                w.setBlockState(q, Blocks.STONE.getDefaultState(), flags);
        }
        var mouth = p.west(7);
        var doorway = Exposure.at(w, mouth, east);
        c.assertTrue(doorway.ground() == 0 && doorway.grit() > 0, "Upwind opening should let grit in");
        var gap = BlockPos.iterate(p.add(-8, 0, -3), p.add(-8, 2, 3));
        for (var q : gap) w.setBlockState(q, Blocks.STONE.getDefaultState(), flags);
        var closed = Exposure.at(w, mouth, east);
        var centre = Exposure.at(w, p, east);
        c.assertTrue(centre.ground() == 0 && centre.grit() == 0 && closed.equals(centre), "Grit leaked into sealed room");
        c.assertTrue(AshStorm.exposure(w, Vec3d.ofBottomCenter(p), .25f, new AshWind.Weather(Math.PI / 4, .4f, 1)) == 0,
                "Diagonal gust reached items on a sealed floor");
        var stick = new ItemEntity(w, p.getX() + .5, p.getY(), p.getZ() + .5, Items.STICK.getDefaultStack());
        stick.setVelocity(Vec3d.ZERO);
        c.assertTrue(!AshStorm.push(stick, east), "Loose item moved inside the sealed room");

        var frame = p.west(8);
        w.setBlockState(frame.up(), Blocks.GLASS_PANE.getDefaultState(), flags);
        c.assertTrue(Exposure.at(w, p, east).equals(centre), "Glass window leaked grit");
        var door = Blocks.OAK_DOOR.getDefaultState().with(Properties.HORIZONTAL_FACING, Direction.EAST);
        for (boolean opened : new boolean[]{false, true, false}) {
            var lower = door.with(Properties.OPEN, opened);
            w.setBlockState(frame, lower, flags);
            w.setBlockState(frame.up(), lower.with(Properties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER), flags);
            c.assertTrue((Exposure.at(w, p, east).grit() > 0) == opened, "Grit ignored door state");
        }
        for (var q : gap) w.setBlockState(q, Blocks.AIR.getDefaultState(), flags);
        var reopened = Exposure.at(w, mouth, east);
        c.assertTrue(reopened.equals(doorway), "Opening the wall did not restore exposure");
        c.assertTrue(AshStorm.push(stick, east), "Opening the wall did not restore drift");
        org.slf4j.LoggerFactory.getLogger("SuccessionTests").info(
                "ROOM_SHELTER open={} canopy={} doorway={} closed={} centre={} reopened={}",
                open, canopy, doorway, closed, centre, reopened);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void windOrganShelter(TestContext c) {
        var w = c.getWorld();
        var p = new BlockPos(1064, 120, 1064);
        var site = p.west();
        var east = new AshWind.Weather(0, .4f, 1);
        var west = new AshWind.Weather(Math.PI, .4f, 1);
        int flags = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
        // Keep the same coordinates and heading when changing widths, as each
        // column has its own orientation. Clear any rows left by a prior run.
        var plot = BlockPos.iterate(site.west(4).north(2), site.south(2));
        for (var q : plot) {
            w.setBlockState(q.down(), Blocks.STONE.getDefaultState(), flags);
            w.setBlockState(q, Blocks.AIR.getDefaultState(), flags);
            w.setBlockState(q.up(), Blocks.AIR.getDefaultState(), flags);
        }
        var open = Exposure.at(w, p, east);
        w.setBlockState(site, Blocks.STONE.getDefaultState(), flags);
        var wall = Exposure.at(w, p, east);
        var tip = AshWonders.PIPE.getDefaultState().with(AshWonders.TIP, true);
        w.setBlockState(site, tip.with(AshWonders.THICKNESS, 1), flags);
        var thin = Exposure.at(w, p, east);
        var wideTip = tip.with(AshWonders.THICKNESS, 3);
        w.setBlockState(site, wideTip, flags);
        var wide = Exposure.at(w, p, east);
        c.assertTrue(wall.below(wide) && wide.below(thin) && thin.below(open), "Wrong fold porosity or width");
        c.assertTrue(Exposure.at(w, p.up(), east).equals(open), "Short fold sheltered air above it");

        var stalk = wideTip.with(AshWonders.TIP, false);
        var heading = WindFold.angle(site, stalk.getRenderingSeed(site.withY(0)));
        double x = Math.cos(heading), z = Math.sin(heading);
        c.assertTrue(WindFold.transmission(stalk, site, 1, -z, x) < WindFold.transmission(stalk, site, 1, x, z),
                "Broad face should catch more wind than the edge");
        w.setBlockState(site, stalk, flags);
        w.setBlockState(site.up(), wideTip, flags);
        var tall = Exposure.at(w, p, east);
        var distant = Exposure.at(w, p.east(2), east);
        c.assertTrue(tall.below(wide) && tall.below(distant), "No additional body shelter or downwind recovery");
        c.assertTrue(Exposure.at(w, p, west).equals(open) && Exposure.at(w, p.east(7), east).equals(open),
                "Wind organ sheltered the upwind side or beyond its reach");
        for (var q : plot) {
            w.setBlockState(q, stalk, flags);
            w.setBlockState(q.up(), wideTip, flags);
        }
        var dense = Exposure.at(w, p, east);
        c.assertTrue(dense.below(tall) && dense.ground() > 0 && dense.grit() > 0, "Stand must slow but not stop wind");
        for (var q : plot) {
            w.setBlockState(q.up(), Blocks.AIR.getDefaultState(), flags);
            w.setBlockState(q, Blocks.AIR.getDefaultState(), flags);
        }
        c.assertTrue(Exposure.at(w, p, east).equals(open), "Shelter persisted after removing the stand");
        org.slf4j.LoggerFactory.getLogger("SuccessionTests").info(
                "ORGAN_SHELTER open={} thinTip={} wideTip={} tall={} distant={} dense={} wall={}",
                open, thin, wide, tall, distant, dense, wall);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void windbreak(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(4, 14, 3));
        var wind = new AshWind.Weather(0, .6f, 0);
        var site = p.west();
        for (int i = -2; i <= 3; i++) w.setBlockState(p.west(i).down(), BlockInit.ASH_BLOCK.getDefaultState());
        var s = Items.STICK;
        var a = Items.AIR;
        c.assertTrue(craft(w, 3, 3, a,a,a, a,s,s, a,s,s).isOf(ItemInit.BRUSH_BARRIER), "Offset grid");
        c.assertTrue(craft(w, 2, 2, a,s,s,a).isOf(ItemInit.FIRE_PLOUGH)
                && craft(w, 2, 2, s,a,a,s).isOf(ItemInit.FIRE_PLOUGH), "Mirrored plough");
        var strips = craft(w, 2, 2, s,s,s,s);
        c.assertTrue(strips.isOf(ItemInit.BRUSH_BARRIER) && strips.getCount() == 1, "Four sticks per grid");
        float bare = AshWind.surfaceExposure(w, p, wind);
        player.setStackInHand(Hand.MAIN_HAND, strips);
        strips.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND,
                new BlockHitResult(Vec3d.ofBottomCenter(site), Direction.UP, site.down(), false)));
        var rail = w.getBlockState(site);
        c.assertTrue(strips.isEmpty() && rail.isOf(BlockInit.BRUSH_BARRIER) && rail.get(Properties.EAST)
                && rail.get(Properties.NORTH) && rail.get(Properties.WEST) && rail.get(Properties.SOUTH), "Incomplete grid");
        c.assertTrue(Block.getDroppedStacks(rail, w, site, null).stream().mapToInt(ItemStack::getCount).sum() == 1,
                "Dismantling duplicated a grid");
        float lee = AshWind.surfaceExposure(w, p, wind);
        float reverse = AshWind.surfaceExposure(w, p, new AshWind.Weather(Math.PI, .6f, 0));
        float distant = AshWind.surfaceExposure(w, p.east(), wind);
        c.assertTrue(bare == 1 && reverse == bare && lee > .4f && lee * .6f < .30f
                && distant > lee && AshWind.surfaceExposure(w, p.up(), wind) == bare, "Wrong wind shadow");
        w.setBlockState(p.west(2), rail);
        c.assertTrue(AshWind.surfaceExposure(w, p, wind) == lee, "Parallel rows multiplied shelter");
        w.removeBlock(p.west(2), false);
        w.removeBlock(site, false);
        w.setBlockState(p.west(2), BlockInit.EMBERBUD.getDefaultState().with(Properties.AGE_3, 3));
        float living = AshWind.surfaceExposure(w, p, wind);
        c.assertTrue(living == .5f, "Mature bud should halve wind");
        w.setBlockState(site, rail);
        float both = AshWind.surfaceExposure(w, p, wind);
        c.assertTrue(both == lee * .5f, "Shelter interaction");
        w.removeBlock(p.west(2), false);
        w.setBlockState(site, Blocks.STONE.getDefaultState());
        float wall = AshWind.surfaceExposure(w, p, wind);
        c.assertTrue(wall < lee, "Solid wall should outperform brush");
        w.removeBlock(site, false);
        org.slf4j.LoggerFactory.getLogger("SuccessionTests").info(
                "SHELTER bare={} brush={} reverse={} second={} bud={} both={} wall={}",
                bare, lee, reverse, distant, living, both, wall);
        for (var type : new Block[]{BlockInit.EMBERBUD, BlockInit.CINDERMOSS}) {
            var ashAir = new DryClimate.Report(40, .04f, 0, 0, 0);
            var random = Random.create(1066);
            int survivors = 0;
            int stock = net.thenotfish.alkimicraft.items.PlantGuide.CAPACITY;
            for (int seed = 0; seed < stock; seed++) {
                w.setBlockState(p, type.getDefaultState());
                // Nine adverse readings from t=0 to t=160, then immediate shelter.
                for (int n = 0; n < 9 && !w.isAir(p); n++)
                    PlantVitality.observe(w, p, w.getBlockState(p), ashAir, 0, bare, random);
                if (!w.isAir(p)) survivors++;
            }
            c.assertTrue(survivors > 0, "One prolonged storm exhausted the test seed stock");
            org.slf4j.LoggerFactory.getLogger("SuccessionTests").info(
                    "WIND_STOCK {} survivors={}/{} after nine adverse readings", type, survivors, stock);
            w.setBlockState(p, type.getDefaultState());
            for (int n = 0; n < 5; n++) PlantVitality.observe(w, p, w.getBlockState(p), ashAir, 0, bare, random);
            var wilted = w.getBlockState(p);
            c.assertTrue(wilted.get(Properties.AGE_3) == 0 && PlantVitality.tint(wilted) != 0xFFFFFF,
                    "Exposed seedling should wilt before death");
            for (float cover : new float[]{lee, living, wall}) {
                w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState());
                w.setBlockState(p, wilted);
                for (int n = 0; n < 3; n++) PlantVitality.observe(w, p, w.getBlockState(p), ashAir, 0, cover * .6f, random);
                c.assertTrue(w.getBlockState(p) == type.getDefaultState(), "Shelter failed to restore the seedling");
                step(c, p, type == BlockInit.EMBERBUD ? 1 : 4);
                c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 1, "Growth failed to resume");
            }
            w.setBlockState(p, type.getDefaultState());
            for (int n = 0; n < 200 && !w.isAir(p); n++) PlantVitality.observe(w, p, w.getBlockState(p), ashAir, 0, bare, random);
            c.assertTrue(w.isAir(p), "Sustained wind never killed exposed seedlings");
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void timedHarvest(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 2, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var tool = Items.SHEARS.getDefaultStack();
        var grass = BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3);
        w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        w.setBlockState(p, grass);
        c.assertTrue(grass.onUse(w, player, hit(p.up())) == net.minecraft.util.ActionResult.PASS
                && w.getBlockState(p) == grass && player.getInventory().count(Items.STICK) == 0,
                "Empty hand cut a dry plume");
        var picking = new PlumeHarvest();
        for (int i = 1; i < PlumeHarvest.HAND_TICKS; i++) picking.advance(player, p);
        c.assertTrue(w.getBlockState(p) == grass, "Hand harvest finished too early");
        player.setStackInHand(Hand.MAIN_HAND, tool);
        for (int i = 1; i < PlumeHarvest.SHEAR_TICKS; i++) picking.advance(player, p);
        c.assertTrue(w.getBlockState(p) == grass && tool.getDamage() == 0, "Switched tool inherited progress");
        player.setSneaking(true);
        c.assertTrue(!picking.advance(player, p), "Sneaking did not cancel");
        player.setSneaking(false);
        for (int i = 1; i < PlumeHarvest.SHEAR_TICKS; i++) picking.advance(player, p);
        c.assertTrue(w.getBlockState(p) == grass && tool.getDamage() == 0, "Cancelled progress leaked");
        picking.advance(player, p);
        picking.advance(player, p);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 2 && tool.getDamage() == 1
                && player.getInventory().count(ItemInit.PLUME_FIBER) == 2, "Shears harvest duplicated");
        step(c, p, 1);
        c.assertTrue(w.getBlockState(p) == grass, "Cut plume did not regrow");
        c.assertTrue(craft(w, 2, 1, ItemInit.PLUME_FIBER, ItemInit.PLUME_FIBER).isOf(Items.STRING),
                "Fiber cannot be spun");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mossPace(TestContext c) {
        var w = c.getWorld();
        var speed = w.getGameRules().get(GameRules.RANDOM_TICK_SPEED);
        int saved = speed.get();
        try {
            speed.set(3, w.getServer());
            compareMoss(c);
        } finally {
            speed.set(saved, w.getServer());
        }
        c.complete();
    }

    private static void compareMoss(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var bud = p.west(2);
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        for (var site : new BlockPos[]{p, p.west(), bud}) {
            w.setBlockState(site.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(site.down(), BlockInit.ASH_BLOCK.getDefaultState());
        }
        int[] alone = new int[4], warm = new int[4], opening = new int[3];
        for (var times : new int[][]{alone, warm}) {
            if (times == warm) {
                w.removeBlock(p, false);
                w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState());
                sow(player, ItemInit.EMBERBUD, bud);
                for (int i = 0; i < 3; i++)
                    opening[i] = (i == 0 ? 0 : opening[i - 1]) + advancePlant(c, bud);
                c.assertTrue(opening[2] >= 123 && opening[2] <= 147, "Bud opening outside expected range");
            }
            sow(player, ItemInit.CINDERMOSS, p);
            for (int i = 0; i < 4; i++) {
                times[i] = i == 0 ? 0 : times[i - 1];
                for (int part = 0; part < 4; part++) times[i] += advancePlant(c, p);
                if (i < 3) c.assertTrue(w.isAir(p.west()), "Moss spread before conversion");
            }
            c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.SAND), "No conversion");
            c.assertTrue(w.getBlockState(p.west()).isOf(BlockInit.CINDERMOSS) == (times == warm),
                    "Expected a daughter only on warm ash");
        }
        c.assertTrue(alone[3] >= 770 && alone[3] <= 910 && warm[3] >= 190 && warm[3] <= 230,
                "Moss did not respond to the mature bud");
        org.slf4j.LoggerFactory.getLogger("SuccessionTests").info("MOSS_PACE seconds alone={} mature={} bud={}",
                alone, warm, opening);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void ashToSand(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var bud = p.west(2);
        for (var spot : new BlockPos[]{p, bud, p.west(), p.east()}) {
            w.setBlockState(spot.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(spot.down(), BlockInit.ASH_BLOCK.getDefaultState());
        }
        sow(player, ItemInit.CINDERMOSS, p);
        step(c, p, 16);
        c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.SAND) && w.isAir(p.west()) && w.isAir(p.east()),
                "Unassisted moss should clean one block without spreading");
        w.removeBlock(p, false);
        w.setBlockState(p.down(), BlockInit.ASH_BLOCK.getDefaultState());
        sow(player, ItemInit.EMBERBUD, bud);
        c.assertTrue(w.getBlockTickScheduler().isQueued(bud, BlockInit.EMBERBUD), "No growth tick");
        step(c, bud, 3);
        c.assertTrue(w.getBlockState(bud).getLuminance() == 9, "Bud did not glow");
        sow(player, ItemInit.CINDERMOSS, p);
        for (int n = 1; n <= 3; n++) {
            step(c, p, 4);
            c.assertTrue(w.getBlockState(p.down()).get(AshBlock.CLEANED) == n, "Wrong exposed sand");
        }
        // Replanting a partial block must keep its progress.
        w.removeBlock(p, false);
        sow(player, ItemInit.CINDERMOSS, p);
        step(c, p, 4);
        c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.SAND), "No sand after cleaning");
        c.assertTrue(w.getBlockState(p.west()).isOf(BlockInit.CINDERMOSS) && w.isAir(p.east()),
                "Moss did not prefer the warmer neighbor");
        var moss = w.getBlockState(p);
        for (int age = 0; age < 3; age++)
            c.assertTrue(Block.getDroppedStacks(moss.with(Properties.AGE_3, age), w, p, null).isEmpty(),
                    "Immature moss dropped spores");
        int extra = 0;
        for (int i = 0; i < 512; i++) {
            int count = Block.getDroppedStacks(moss, w, p, null).stream()
                    .filter(s -> s.isOf(ItemInit.CINDERMOSS)).mapToInt(ItemStack::getCount).sum();
            c.assertTrue(count == 1 || count == 2, "Unexpected spore yield");
            extra += count - 1;
        }
        c.assertTrue(extra > 0 && extra < 256, "Bonus spore should be occasional");
        w.removeBlock(p, false);
        sow(player, ItemInit.CINDERMOSS, p);
        c.assertTrue(w.isAir(p), "Replanted moss on depleted sand");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void gravelAndFrostbell(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(p.down(), Blocks.GRAVEL.getDefaultState());
        w.setBlockState(p.up(2), Blocks.SEA_LANTERN.getDefaultState());
        sow(player, ItemInit.OCHRE_ROSETTE, p);
        step(c, p, 3);
        c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.GRAVEL), "Dry rosette grew");
        for (var wall : Direction.Type.HORIZONTAL) {
            var side = p.north().down().offset(wall);
            if (!side.equals(p.down())) w.setBlockState(side, Blocks.STONE.getDefaultState());
        }
        w.setBlockState(p.north().down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(p.north().down(), Blocks.WATER.getDefaultState());
        w.setBlockState(p.east().down(), BlockInit.TOXIC_SEWAGE.getDefaultState());
        step(c, p, 3);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 0, "Polluted rosette grew");
        w.setBlockState(p.east().down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p.north().up(), Blocks.SEA_LANTERN.getDefaultState());
        c.runAtTick(5, () -> {
            step(c, p, 3);
            c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.SAND), "Rosette failed to weather gravel");
            w.removeBlock(p, false);
            w.setBlockState(p.north().down(), Blocks.STONE.getDefaultState());
            sow(player, ItemInit.FROSTBELL, p);
            c.assertTrue(w.isAir(p) && !player.getMainHandStack().isEmpty(), "Frostbell started on dry sand");
            w.setBlockState(p.north().down(), BlockInit.TOXIC_SEWAGE.getDefaultState());
            sow(player, ItemInit.FROSTBELL, p);
            c.assertTrue(w.isAir(p), "Frostbell drank sewage");
            w.setBlockState(p.north().down(), Blocks.WATER.getDefaultState());
            sow(player, ItemInit.FROSTBELL, p);
            c.assertTrue(w.getBlockState(p).isOf(BlockInit.FROSTBELL), "Fresh water did not support frostbell");
            step(c, p, 3);
            c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 0, "Indoor dew");
            c.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void rainInteriors(TestContext c) {
        RainInteriorTrial.verify(c);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void weatherScale(TestContext c) {
        RegionalPlots.verify(c);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void climateDebugMap(TestContext c) {
        ClimateMapTrial.verify(c);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void plantSaveCompatibility(TestContext c) {
        PlantSurvivalTrial.compatibility(c);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void harvestStressAndReplant(TestContext c) throws java.io.IOException {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var bush = new BlockPos(-456, 96, -456);
        var grass = bush.east();
        var bell = bush.east(2);
        var bud = bush.east(3);
        var plants = new BlockPos[]{bush, grass, bell, bud};
        var adverse = new DryClimate.Report(34, .045f, 0, .02f, .02f);
        var rng = Random.create(12);
        // The reusable test world may still contain flowing water from the previous sowing.
        for (var q : BlockPos.iterate(bush.add(-2, -2, -2), bud.add(2, 1, 2)))
            if (!w.getFluidState(q).isEmpty()) w.setBlockState(q, Blocks.AIR.getDefaultState());
        for (var p : plants) {
            w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(p.down(), (p.equals(bud) ? BlockInit.ASH_BLOCK : Blocks.SAND).getDefaultState());
        }
        w.setBlockState(bush, BlockInit.SEA_BUCKTHORN.getDefaultState().with(Properties.AGE_5, 5));
        w.setBlockState(grass, BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3));
        w.setBlockState(bell, BlockInit.FROSTBELL.getDefaultState().with(Properties.AGE_3, 3));
        w.setBlockState(bud, BlockInit.EMBERBUD.getDefaultState().with(Properties.AGE_3, 3));
        for (var p : plants) {
            for (int n = 0; n < 3; n++)
                PlantVitality.observe(w, p, w.getBlockState(p), adverse, 0, p.equals(bud) ? .5f : .2f, rng);
            c.assertTrue(PlantVitality.stress(w.getBlockState(p)) == 3, "Mature plant ignored damage at " + p);
        }
        w.getBlockState(bush).onUseWithItem(ItemStack.EMPTY, w, player, Hand.MAIN_HAND, hit(bush.up()));
        w.getBlockState(bell).onUse(w, player, hit(bell.up()));
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        var picking = new PlumeHarvest();
        for (int n = 0; n < PlumeHarvest.HAND_TICKS; n++) picking.advance(player, grass);
        c.assertTrue(w.getBlockState(bush).get(Properties.AGE_5) == 4
                && w.getBlockState(grass).get(Properties.AGE_3) == 2
                && w.getBlockState(bell).get(Properties.AGE_3) == 1, "Harvest did not lower ages");
        var chunk = w.getWorldChunk(bush);
        var restored = PlantSurvivalTrial.reload(w, chunk);
        c.assertTrue(restored != chunk, "Read live chunk instead of saved data");
        for (var p : plants) {
            var saved = restored.getBlockState(p);
            c.assertTrue(saved == w.getBlockState(p) && PlantVitality.stress(saved) == 3,
                    "Harvest or region reload cleared damage at " + p);
            PlantVitality.observe(w, p, saved, adverse, 0, p.equals(bud) ? .5f : .2f, rng);
            c.assertTrue(PlantVitality.stress(w.getBlockState(p)) == 4, "Reload did not resume damage at " + p);
            w.breakBlock(p, true, player);
            c.assertTrue(w.isAir(p), "Old plant remains at " + p);
        }
        // Frostbell planting requires fresh water. Add it only after the drought checks.
        w.setBlockState(bell.north().down(), Blocks.WATER.getDefaultState());
        var seeds = new Item[]{ItemInit.SEA_BUCKTHORN_FRUITS, ItemInit.PLUMEGRASS, ItemInit.FROSTBELL, ItemInit.EMBERBUD};
        var crops = new Block[]{BlockInit.SEA_BUCKTHORN, BlockInit.PLUMEGRASS, BlockInit.FROSTBELL, BlockInit.EMBERBUD};
        for (int i = 0; i < plants.length; i++) {
            sow(player, seeds[i], plants[i]);
            c.assertTrue(player.getMainHandStack().isEmpty() && w.getBlockState(plants[i]) == crops[i].getDefaultState()
                    && PlantVitality.stress(w.getBlockState(plants[i])) == 0, "Replant inherited damage at " + plants[i]);
        }
        org.slf4j.LoggerFactory.getLogger("PlantSurvivalTrial").info(
                "LIFE_REPLANT ages=5->4,3->2,3->1 stress=3 regionReload=3 next=4 newSeed=0 plants=4");
        for (var p : plants) w.removeBlock(p, false);
        w.setBlockState(bell.north().down(), Blocks.AIR.getDefaultState());
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void plantSurvival(TestContext c) {
        PlantSurvivalTrial.compare(c);
        PlantSurvivalTrial.sampling(c);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dryShowers(TestContext c) {
        RainTrial.verify(c.getWorld());
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dryPioneerBed(TestContext c) {
        RainTrial.pioneerBed(c.getWorld());
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void droughtAndRecovery(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 12, 3));
        var grid = net.thenotfish.alkimicraft.blocks.BrushBarrier.GRID;
        w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        var seed = BlockInit.PLUMEGRASS.getDefaultState().with(grid, true);
        var parched = new DryClimate.Report(38, .06f, 0, .06f, 0);
        var bed = new DryClimate.Report(38, .09f, 0, .34f, 0);
        w.setBlockState(p, seed);
        for (int i = 0; i < 4; i++) PlantVitality.observe(w, p, w.getBlockState(p), parched, 18000, .25f, w.random);
        c.assertTrue(w.getBlockState(p).get(PlumeDew.DROUGHT) == 4, "No gradual drought stress");
        for (int i = 0; i < 2; i++) PlantVitality.observe(w, p, w.getBlockState(p), bed, 6000, .25f, w.random);
        c.assertTrue(w.getBlockState(p) == seed, "Restored ground did not save the seedling");
        for (int i = 0; i < 7; i++) PlantVitality.observe(w, p, w.getBlockState(p), parched, 18000, .25f, w.random);
        c.assertTrue(w.getBlockState(p) == BlockInit.BRUSH_BARRIER.getDefaultState(), "Death removed the grid");
        var drops = w.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                new net.minecraft.util.math.Box(p), item -> true);
        c.assertTrue(drops.size() == 1 && drops.getFirst().getStack().isOf(ItemInit.PLUMEGRASS)
                && drops.getFirst().getStack().getCount() == 1, "Drought should return only the seed");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dewNeedsShelterAndHumidity(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 12, 3));
        var wet = new DryClimate.Report(32, .65f, 0, 1, 1);
        var stems = BlockInit.PLUMEGRASS.getDefaultState().with(net.minecraft.state.property.Properties.AGE_3, 3);
        for (int i = 0; i < 4; i++) {
            var site = p.add(i % 2, 0, i / 2);
            w.setBlockState(site.down(), Blocks.SAND.getDefaultState());
            w.setBlockState(site, stems);
            if (i == 0) PlumeDew.observe(w, p, wet, 18000);
        }
        for (int i = 0; i <= 120; i++) PlumeDew.observe(w, p, wet, i * 100);
        c.assertTrue(w.getBlockState(p).get(PlumeDew.BEADS) == 0, "Daylight saturated a wet stand");
        w.setBlockState(p.up(2), Blocks.GLASS.getDefaultState());
        PlumeDew.observe(w, p, wet, 18000);
        w.removeBlock(p.up(2), false);
        PlumeDew.observe(w, p, new DryClimate.Report(45, .8f, 0, 1, 1), 18000);
        PlumeDew.observe(w, p, new DryClimate.Report(30, .04f, 0, 1, 1), 18000);
        c.assertTrue(w.getBlockState(p).get(PlumeDew.BEADS) == 0, "Isolated, covered, hot or dry grass collected dew");
        PlumeDew.observe(w, p, wet, 18000);
        c.assertTrue(w.getBlockState(p).get(PlumeDew.BEADS) <= 1, "Too much dew in one sample");
        c.assertTrue(PlumeDew.condensationChance(wet, 6000) == 0, "Daylight collected moisture");
        float marginal = PlumeDew.condensationChance(new DryClimate.Report(40, .068f, 0, 1, 1), 18000);
        c.assertTrue(marginal > 0 && marginal < .06f && PlumeDew.condensationChance(wet, 18000) > marginal,
                "Cool humid air should condense faster");
        for (int i = 0; i < 1000; i++) PlumeDew.observe(w, p, wet, 18000);
        c.assertTrue(w.getBlockState(p).get(PlumeDew.BEADS) == 6, "Dew cap");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void pressStorage(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = c.getAbsolutePos(new BlockPos(3, 6, 3));
        var main = Hand.MAIN_HAND;
        w.setBlockState(p, BlockInit.PRESS.getDefaultState());
        var empty = w.getBlockState(p);
        c.assertTrue(!empty.get(PressBlock.LOADED) && !empty.get(PressBlock.OUTPUT)
                && empty.get(PressBlock.VESSEL) == 0 && empty.get(PressBlock.FILL) == 0,
                "New press displays phantom contents");
        player.setStackInHand(main, ItemInit.WET_PLUME_FIBER.getDefaultStack());
        PressTrial.click(player, p, main, false);
        c.assertTrue(!player.getMainHandStack().isEmpty(), "Press lost input without glass");
        player.setStackInHand(main, new ItemStack(Items.GLASS_BOTTLE, 3));
        PressTrial.click(player, p, main, true);
        c.assertTrue(player.getMainHandStack().getCount() == 2, "Press swallowed bottle stack");
        player.setStackInHand(main, Items.STICK.getDefaultStack());
        PressTrial.click(player, p, main, false);
        c.assertTrue(!player.getMainHandStack().isEmpty(), "Invalid recipe consumed stick");
        player.setStackInHand(main, ItemInit.WET_PLUME_FIBER.getDefaultStack());
        PressTrial.click(player, p, main, false);
        PressTrial.click(player, p, main, false);
        c.assertTrue(player.getMainHandStack().isOf(ItemInit.WET_PLUME_FIBER), "Cancellation lost input");
        PressTrial.click(player, p, main, false);
        var saved = w.getBlockEntity(p).createNbt(w.getRegistryManager());
        w.removeBlockEntity(p);
        var restored = new PressEntity(p, w.getBlockState(p));
        restored.read(saved, w.getRegistryManager());
        w.addBlockEntity(restored);
        restored.finish();
        restored.finish();
        PressTrial.click(player, p, main, true);
        c.assertTrue(player.getMainHandStack().isOf(ItemInit.GREYWATER_BOTTLE)
                && DewBowl.amount(player.getMainHandStack()) == 1, "Reload duplicated/lost liquid");
        PressTrial.click(player, p, main, true);
        player.setStackInHand(main, ItemInit.WET_PLUME_FIBER.getDefaultStack());
        PressTrial.click(player, p, main, false);
        w.breakBlock(p, true);
        var drops = w.getEntitiesByClass(net.minecraft.entity.ItemEntity.class,
                new net.minecraft.util.math.Box(p).expand(1), e -> true);
        for (var item : new Item[]{ItemInit.WET_PLUME_FIBER, ItemInit.PLUME_FIBER,
                ItemInit.GREYWATER_BOTTLE, ItemInit.PLUME_PRESS})
            c.assertTrue(drops.stream().map(e -> e.getStack()).filter(stack -> stack.isOf(item))
                    .mapToInt(ItemStack::getCount).sum() == 1, "Lost or duplicate drop " + item);
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dewBowl(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 2, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        var ripe = BlockInit.PLUMEGRASS.getDefaultState().with(Properties.AGE_3, 3).with(PlumeDew.BEADS, 6);
        w.setBlockState(p, ripe);
        var hit = hit(p.up());
        c.assertTrue(ripe.onUse(w, player, hit) == net.minecraft.util.ActionResult.PASS
                && w.getBlockState(p) == ripe, "Empty hand harvested dew");
        player.setStackInHand(Hand.MAIN_HAND, ItemInit.WOODEN_BUCKET.getDefaultStack());
        ripe.onUseWithItem(player.getMainHandStack(), w, player, Hand.MAIN_HAND, hit);
        c.assertTrue(w.getBlockState(p) == ripe && player.getMainHandStack().isOf(ItemInit.WOODEN_BUCKET),
                "Large bucket collected a tiny drop");
        player.setStackInHand(Hand.OFF_HAND, Items.BOWL.getDefaultStack());
        ripe.onUseWithItem(player.getOffHandStack(), w, player, Hand.OFF_HAND, hit);
        c.assertTrue(w.getBlockState(p) == ripe && DewBowl.amount(player.getOffHandStack()) == 0,
                "Bowl bypassed pressing");
        player.getInventory().selectedSlot = 8;
        var picking = new PlumeHarvest();
        var press = p.east();
        for (int n = 1; n <= DewBowl.CAPACITY; n++) {
            w.setBlockState(p, ripe);
            var bowl = player.getOffHandStack();
            player.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            for (int i = 0; i < PlumeHarvest.HAND_TICKS; i++) picking.advance(player, p);
            var cut = w.getBlockState(p);
            picking.advance(player, p);
            player.setStackInHand(Hand.OFF_HAND, bowl);
            c.assertTrue(cut.get(PlumeDew.BEADS) == 0 && cut.get(Properties.AGE_3) == 2
                    && player.getInventory().count(ItemInit.WET_PLUME_FIBER) == 1, "Duplicate harvest");
            PressTrial.cycle(player, press);
            c.assertTrue(DewBowl.amount(player.getOffHandStack()) == n
                    && player.getInventory().count(ItemInit.WET_PLUME_FIBER) == 0
                    && player.getInventory().count(ItemInit.PLUME_FIBER) == n, "Press duplicated fiber or water");
        }
        player.getInventory().offerOrDrop(ItemInit.WET_PLUME_FIBER.getDefaultStack());
        PressTrial.cycle(player, press);
        c.assertTrue(player.getInventory().count(ItemInit.WET_PLUME_FIBER) == 1, "Full bowl consumed fiber");
        player.setStackInHand(Hand.MAIN_HAND, player.getOffHandStack());
        player.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
        var barrel = BlockInit.WOODEN_BARREL_SEWAGE.getDefaultState().with(Properties.LEVEL_3, 1);
        w.setBlockState(p, barrel);
        var full = player.getMainHandStack();
        player.setStackInHand(Hand.MAIN_HAND, DewBowl.withAmount(full, 7));
        barrel.onUseWithItem(player.getMainHandStack(), w, player, Hand.MAIN_HAND, hit);
        c.assertTrue(w.getBlockState(p) == barrel && DewBowl.amount(player.getMainHandStack()) == 7, "Partial pour");
        player.setStackInHand(Hand.MAIN_HAND, full);
        barrel.onUseWithItem(full, w, player, Hand.MAIN_HAND, hit);
        c.assertTrue(w.getBlockState(p).get(Properties.LEVEL_3) == 2
                && player.getMainHandStack().isOf(Items.BOWL)
                && DewBowl.amount(player.getMainHandStack()) == 0, "Empty bowl not returned");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void dewAmounts(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 2, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var barrel = (net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel) BlockInit.WOODEN_BARREL_SEWAGE;
        w.setBlockState(p, barrel.getDefaultState().with(Properties.LEVEL_3, 1));
        for (int count : new int[]{1, 3, 5, 2}) {
            var stack = new ItemStack(ItemInit.SOOT_DEW, count);
            player.setStackInHand(Hand.MAIN_HAND, stack);
            barrel.onUseWithItem(stack, w.getBlockState(p), w, p, player, Hand.MAIN_HAND, hit(p.up()));
            int consumed = count == 3 || count == 5 ? 2 : 0;
            c.assertTrue(stack.getCount() == count - consumed, "Consumed excess dew");
        }
        c.assertTrue(w.getBlockState(p).get(Properties.LEVEL_3) == 3, "Partial rain and dew should mix");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void barrelUnderGlass(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 12, 3));
        // Place above the test structure barrier to allow real sky exposure.
        w.setBlockState(p, BlockInit.WOODEN_BARREL.getDefaultState());
        var barrel = (WoodenBarrelEntity) w.getBlockEntity(p);
        barrel.setStack(0, Items.STICK.getDefaultStack());
        for (int i = 0; i < 4; i++) DryClimate.collect(w, p, 1);
        barrel.clear();
        c.assertTrue(DryClimate.exposed(w, p), "Test fixture is roofed");
        DryClimate.collect(w, p, .5f);
        DryClimate.collect(w, p, .5f);
        var data = barrel.createNbt(w.getRegistryManager());
        c.assertTrue(data.getInt("wetSteps") == 2, "Missing wet steps");
        w.removeBlock(p, false);
        w.setBlockState(p, BlockInit.WOODEN_BARREL.getDefaultState());
        ((WoodenBarrelEntity) w.getBlockEntity(p)).readNbt(data, w.getRegistryManager());
        w.setBlockState(p.up(2), Blocks.GLASS.getDefaultState());
        for (int i = 0; i < 10; i++) DryClimate.collect(w, p, 1);
        w.removeBlock(p.up(2), false);
        DryClimate.collect(w, p, 0);
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.WOODEN_BARREL), "Dry or roofed barrel filled");
        DryClimate.collect(w, p, 1);
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.WOODEN_BARREL_SEWAGE), "Reload lost progress");
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        player.setStackInHand(Hand.MAIN_HAND, ItemInit.WOODEN_BUCKET.getDefaultStack());
        var use = BlockInit.SEWAGE_BARREL_BEHAVIOR.get(ItemInit.WOODEN_BUCKET);
        use.interact(w.getBlockState(p), w, p, player, Hand.MAIN_HAND, player.getMainHandStack());
        c.assertTrue(player.getMainHandStack().isOf(ItemInit.WOODEN_BUCKET), "Partial extraction");
        for (int level = 1; level <= 3; level++) {
            var state = w.getBlockState(p);
            c.assertTrue(state.isOf(BlockInit.WOODEN_BARREL_SEWAGE)
                    && state.get(Properties.LEVEL_3) == level, "Wrong stage " + level);
            for (int i = 0; i < 3; i++) DryClimate.collect(w, p, 1);
        }
        use.interact(w.getBlockState(p), w, p, player, Hand.MAIN_HAND, player.getMainHandStack());
        c.assertTrue(player.getMainHandStack().isOf(ItemInit.SEWAGE_WOODEN_BUCKET)
                && w.getBlockState(p).isOf(BlockInit.WOODEN_BARREL), "Contamination lost");
        w.setBlockState(p, BlockInit.WOODEN_BARREL_WATER.getDefaultState());
        for (int i = 0; i < 5; i++) DryClimate.collect(w, p, 1);
        c.assertTrue(w.getBlockState(p).equals(BlockInit.WOODEN_BARREL_WATER.getDefaultState()), "Clean water changed");
        w.removeBlock(p, false);
        c.complete();
    }
}
