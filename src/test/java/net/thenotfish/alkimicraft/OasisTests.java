package net.thenotfish.alkimicraft;

import net.minecraft.state.property.Properties;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.blocks.LoamySandBlock;
import net.thenotfish.alkimicraft.blocks.PlantWaterTrial;
import net.thenotfish.alkimicraft.blocks.IrrigationTrial;
import net.thenotfish.alkimicraft.blocks.IrrigatedPlantsTrial;
import net.thenotfish.alkimicraft.blocks.WaterBasinTrial;
import net.thenotfish.alkimicraft.init.StructureInit;
import net.thenotfish.alkimicraft.blocks.entities.TipiFireEntity;

import net.minecraft.block.Blocks;
import net.minecraft.block.FluidDrainable;
import net.minecraft.item.BucketItem;
import net.minecraft.fluid.Fluids;
import net.thenotfish.alkimicraft.blocks.BlockProperties;
import net.thenotfish.alkimicraft.blocks.LoggableFluidsEnum;
import net.thenotfish.alkimicraft.blocks.entities.PackingTableBlockEntity;
import net.thenotfish.alkimicraft.init.EntityInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.items.CreatureInBag;

import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockPos;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.thenotfish.alkimicraft.blocks.LeveledBarrel;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.PlantGuide;
import net.minecraft.util.Hand;

public class OasisTests implements FabricGameTest {
    private static void randomTicks(TestContext c, BlockPos p, int n) {
        var w = c.getWorld();
        for (int i = 0; i < n; i++) {
            var state = w.getBlockState(p);
            c.assertTrue(state.hasRandomTicks(), "Plant should receive random ticks");
            state.randomTick(w, p, w.random);
        }
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void waterAtChunkEdge(TestContext c) { PlantWaterTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void channelNetwork(TestContext c) { IrrigationTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void irrigatedPlants(TestContext c) { IrrigatedPlantsTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void bucketOutsideDry(TestContext c) { WaterBasinTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void stoneMortar(TestContext c) { MortarTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void grindingTable(TestContext c) { MortarTrial.table(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void harvestFrame(TestContext c) { HarvestFrameTrial.verify(c); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void branchSupport(TestContext context) { BlockInteractionTrial.stems(context); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void mineralBlocks(TestContext context) { BlockInteractionTrial.minerals(context); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void fireInputs(TestContext context) { ContainerTrial.fire(context); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void barrelContainers(TestContext context) { ContainerTrial.verify(context); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void pressingPacket(TestContext context) { ContainerTrial.pressing(context); }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void discoveryCoverage(TestContext c) {
        var server = c.getWorld().getServer();
        var manager = server.getRecipeManager();
        var rewards = new java.util.HashSet<net.minecraft.util.Identifier>();
        for (var entry : server.getAdvancementLoader().getAdvancements()) {
            var id = entry.id();
            if (!id.getNamespace().equals(AlkimiCraft.MOD_ID) || !id.getPath().startsWith("recipes/")) continue;
            c.assertTrue(!entry.value().criteria().isEmpty(), "Missing material " + id);
            for (var criterion : entry.value().criteria().values()) {
                c.assertTrue(criterion.conditions() instanceof net.minecraft.advancement.criterion.InventoryChangedCriterion.Conditions test
                        && test.items().size() == 1 && net.minecraft.registry.Registries.ITEM.stream()
                        .anyMatch(item -> test.items().getFirst().test(item.getDefaultStack())), "No matching material " + id);
            }
            for (var recipe : entry.value().rewards().recipes()) {
                c.assertTrue(manager.get(recipe).isPresent(), "Missing recipe " + recipe);
                c.assertTrue(rewards.add(recipe), "Duplicate discovery " + recipe);
            }
        }
        int count = 0;
        for (var entry : manager.values()) {
            if (!entry.id().getNamespace().equals(AlkimiCraft.MOD_ID)) continue;
            var recipe = entry.value();
            boolean visible = recipe instanceof net.minecraft.recipe.CraftingRecipe
                    || recipe instanceof net.minecraft.recipe.AbstractCookingRecipe;
            c.assertTrue(visible == rewards.contains(entry.id()), "Wrong book coverage " + entry.id());
            if (!visible) continue;
            count++;
            c.assertTrue(!recipe.isIgnoredInRecipeBook() && !recipe.isEmpty(), "Unusable recipe " + entry.id());
        }
        c.assertTrue(rewards.contains(net.minecraft.util.Identifier.ofVanilla("bowl")), "Missing vanilla bowl");
        org.slf4j.LoggerFactory.getLogger("OasisTests").info("BOOK_COVERAGE {} discoverable mod recipes", count);
        c.complete();
    }

    private static double turnDegrees(double from, double to) {
        return Math.toDegrees(Math.abs(Math.IEEEremainder(to - from, Math.TAU)));
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void windCycle(TestContext c) {
        for (int octant = 0; octant < 8; octant++) {
            var wind = new AshWind.Weather(Math.toRadians(octant * 45 - 90), .4f, 0);
            c.assertTrue(wind.bearing() == octant * 45, "Wind compass points the wrong way");
        }
        // Cross both day and front boundaries, including turns across the angle wrap.
        int ticks = 24 * 24000;
        int north = 0, south = 0, west = 0, peaks = 0;
        double sumX = 0, sumZ = 0, maxTurn = 0, peakHeading = 0, maxDrift = 0;
        float lowest = 1, highest = 0, maxChange = 0;
        var previous = AshWind.forecast(0);
        for (int tick = 0; tick < ticks; tick++) {
            var weather = AshWind.forecast(tick);
            if (tick > 0 && tick % 997 == 0)
                c.assertTrue(previous.equals(AshWind.forecast(tick - 1)), "Wind depends on sampling order");
            float speed = weather.openWind(64);
            c.assertTrue(speed > 0 && speed <= weather.openWind(180) && weather.openWind(180) <= 1,
                    "Wind out of range");
            c.assertTrue(weather.storm() >= 0 && weather.storm() <= 1, "Storm out of range");
            if (weather.storm() == 1) {
                if (previous.storm() < 1) {
                    peaks++;
                    peakHeading = weather.angle();
                }
                maxDrift = Math.max(maxDrift, turnDegrees(peakHeading, weather.angle()));
            } else if (weather.storm() == 0) {
                lowest = Math.min(lowest, speed);
                highest = Math.max(highest, speed);
            }
            maxChange = Math.max(maxChange, Math.abs(speed - previous.openWind(64)));
            maxTurn = Math.max(maxTurn, turnDegrees(previous.angle(), weather.angle()));
            double x = weather.x(), z = weather.z();
            sumX += x;
            sumZ += z;
            if (z < -.7) north++;
            if (z > .7) south++;
            if (x < -.25) west++;
            previous = weather;
        }
        org.slf4j.LoggerFactory.getLogger("OasisTests").info(
                "WIND_CYCLE ticks={} north={} south={} west={} meanDegrees={} maxDegreesPerTick={} galeDrift={} breeze={}..{} maxChange={}",
                ticks, north, south, west, Math.toDegrees(Math.atan2(sumZ, sumX)), maxTurn, maxDrift,
                lowest, highest, maxChange);
        c.assertTrue(peaks == ticks / 18000, "Unexpected number of storm peaks");
        c.assertTrue(maxDrift <= 25, "Gale changed direction during the storm peak");
        c.assertTrue(lowest < .3f && highest > .5f, "Missing calm spells or gusts between storms");
        c.assertTrue(maxTurn <= 2 && maxChange <= .025f, "Wind changed abruptly");
        c.assertTrue(sumX > sumZ && sumZ > 0, "Lost the prevailing east-southeast wind");
        c.assertTrue(Math.min(west, Math.min(north, south)) >= ticks / 1000, "Missing crosswinds or reversals");
        c.assertTrue(AshWind.strength(c.getWorld(), c.getAbsolutePos(BlockPos.ORIGIN)) == 0, "Overworld wind");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void rockFaces(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(net.minecraft.world.GameMode.SURVIVAL);
        var rock = c.getAbsolutePos(new BlockPos(3, 3, 3));
        w.setBlockState(rock.north().east(), Blocks.WATER.getDefaultState());
        for (var face : net.minecraft.util.math.Direction.values()) {
            var p = rock.offset(face);
            w.setBlockState(rock, BlockInit.SILTSTONE.getDefaultState());
            if (p.equals(rock.down())) w.setBlockState(p, Blocks.AIR.getDefaultState());
            else w.setBlockState(rock.down(), Blocks.STONE.getDefaultState());
            var hit = new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofCenter(rock)
                    .offset(face, .5), face, rock, false);
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.ROCK_LICHEN_SPORES.getDefaultStack());
            player.getMainHandStack().useOnBlock(new net.minecraft.item.ItemUsageContext(player, Hand.MAIN_HAND, hit));
            c.assertTrue(w.getBlockState(p).isOf(BlockInit.ROCK_LICHEN)
                    && w.getBlockState(p).get(Properties.FACING) == face, "Failed placement " + face);
            randomTicks(c, p, 3);
            c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 3, "Growth " + face);
            c.assertTrue(w.getBlockState(rock).isOf(p.equals(rock.down()) ? BlockInit.SILTSTONE : Blocks.GRAVEL),
                    "Wrong weathering " + face);
            w.setBlockState(rock, Blocks.AIR.getDefaultState());
            c.assertTrue(w.isAir(p), "Detached patch " + face);
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lichenAfterPurification(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var wall = p.north();
        var pool = p.south().down(2);
        w.setBlockState(wall, BlockInit.CALCAREOUS_SANDSTONE.getDefaultState());
        w.setBlockState(p, BlockInit.ROCK_LICHEN.getDefaultState()
                .with(Properties.FACING, net.minecraft.util.math.Direction.SOUTH));
        randomTicks(c, p, 3);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 0, "Dry lichen grew");
        w.setBlockState(pool.down(), Blocks.SAND.getDefaultState());
        var reed = BlockInit.BLOCK_REED.getDefaultState();
        w.setBlockState(pool, reed.with(BlockProperties.fluidLogged, LoggableFluidsEnum.TOXIC_SEWAGE));
        w.setBlockState(pool.up(), reed);
        w.setBlockState(pool.up(2), reed);
        randomTicks(c, p, 3);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 0, "Sewage fed lichen");
        randomTicks(c, pool.up(2), 1);
        randomTicks(c, p, 3);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 3, "No growth after purification");
        c.assertTrue(w.getBlockState(wall).isOf(BlockInit.CALCAREOUS_SANDSTONE), "Overhang collapsed");
        var drops = net.minecraft.block.Block.getDroppedStacks(w.getBlockState(p), w, p, null);
        c.assertTrue(drops.stream().filter(stack -> stack.isOf(ItemInit.ROCK_LICHEN_SPORES))
                .mapToInt(ItemStack::getCount).sum() == 2, "Wrong wall harvest");
        w.breakBlock(p, true);
        c.assertTrue(w.isAir(p) && w.getBlockState(wall).isOf(BlockInit.CALCAREOUS_SANDSTONE), "Harvest damaged wall");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void succession(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var soil = p.down();
        var water = soil.north();
        w.setBlockState(soil.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(soil, Blocks.STONE.getDefaultState());
        w.setBlockState(p, BlockInit.ROCK_LICHEN.getDefaultState());
        w.setBlockState(water, Blocks.WATER.getDefaultState());
        randomTicks(c, p, 2);
        c.assertTrue(w.getBlockState(soil).isOf(Blocks.STONE), "Early weathering");
        randomTicks(c, p, 1);
        c.assertTrue(w.getBlockState(soil).isOf(Blocks.GRAVEL), "Weathering failed");
        w.setBlockState(p, BlockInit.SAND_CRUST.getDefaultState());
        w.setBlockState(soil.east(), Blocks.SAND.getDefaultState());
        w.setBlockState(soil.east(2), Blocks.SAND.getDefaultState());
        randomTicks(c, p, 3);
        c.assertTrue(w.getBlockState(soil).isOf(BlockInit.LOAMY_SAND), "No crust soil");
        c.assertTrue(w.getBlockState(p.east()).isOf(BlockInit.SAND_CRUST), "Missing bud");
        randomTicks(c, p.east(), 20);
        c.assertTrue(w.isAir(p.east(2)), "Second generation spread");
        w.setBlockState(water, Blocks.AIR.getDefaultState());
        randomTicks(c, p, 4);
        c.assertTrue(w.getBlockState(soil).isOf(Blocks.SAND), "No erosion");
        w.setBlockState(water, Blocks.WATER.getDefaultState());
        w.setBlockState(soil.west(), Blocks.SAND.getDefaultState());
        randomTicks(c, p, 6);
        c.assertTrue(w.isAir(p.west()), "Repeat budding");
        w.setBlockState(p, BlockInit.RESURRECTION_GRASS.getDefaultState());
        randomTicks(c, p, 3);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 2, "Grass should turn green without shelter");
        c.assertTrue(w.getBlockState(soil).isOf(BlockInit.LOAMY_SAND), "Flowered without shelter");
        w.setBlockState(p.west(), BlockInit.SEA_BUCKTHORN.getDefaultState().with(Properties.AGE_5, 4));
        randomTicks(c, p, 3);
        c.assertTrue(w.getBlockState(soil).isOf(BlockInit.SANDY_LOAM), "No meadow soil");
        w.setBlockState(p.west(), Blocks.AIR.getDefaultState());
        randomTicks(c, p, 3);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 2, "Watered grass wilted");
        w.setBlockState(water, Blocks.AIR.getDefaultState());
        randomTicks(c, p, 2);
        c.assertTrue(w.getBlockState(soil).isOf(BlockInit.SANDY_LOAM), "No recovery window");
        randomTicks(c, p, 1);
        c.assertTrue(w.getBlockState(soil).isOf(BlockInit.LOAMY_SAND), "No regression");
        w.setBlockState(water, Blocks.WATER.getDefaultState());
        randomTicks(c, p, 1);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 1, "Grass failed to revive");
        w.setBlockState(p.west(), BlockInit.DESERT_POPLAR_LOG.getDefaultState());
        randomTicks(c, p, 2);
        c.assertTrue(w.getBlockState(soil).isOf(BlockInit.SANDY_LOAM), "Poplar shelter failed");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void pioneerSeeds(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var player = c.createMockPlayer(net.minecraft.world.GameMode.SURVIVAL);
        var seeds = java.util.List.of(ItemInit.ROCK_LICHEN_SPORES, ItemInit.SAND_CRUST_SPORES,
                ItemInit.GLASSWORT_SEEDS, ItemInit.RESURRECTION_GRASS_SEEDS);
        var floors = java.util.List.of(Blocks.STONE, Blocks.SAND, BlockInit.SALINE_SAND, BlockInit.LOAMY_SAND);
        var hit = new net.minecraft.util.hit.BlockHitResult(net.minecraft.util.math.Vec3d.ofBottomCenter(p),
                net.minecraft.util.math.Direction.UP, p.down(), false);
        w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
        w.setBlockState(p.north().down(), Blocks.WATER.getDefaultState());
        w.setBlockState(p.west(), BlockInit.DESERT_POPLAR_LOG.getDefaultState());
        for (int i = 0; i < seeds.size(); i++) {
            var seed = seeds.get(i);
            w.setBlockState(p.down(), floors.get(i).getDefaultState());
            player.setStackInHand(Hand.MAIN_HAND, seed.getDefaultStack());
            player.getMainHandStack().useOnBlock(new net.minecraft.item.ItemUsageContext(player, Hand.MAIN_HAND, hit));
            c.assertTrue(player.getMainHandStack().isEmpty(), "Seed not consumed");
            c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 0, "Not freshly sown");
            randomTicks(c, p, 3);
            var harvest = net.minecraft.block.Block.getDroppedStacks(w.getBlockState(p), w, p, null);
            c.assertTrue(harvest.stream().filter(stack -> stack.isOf(seed)).mapToInt(ItemStack::getCount).sum() == 2,
                    "Expected two seeds from " + seed);
            w.setBlockState(p, Blocks.AIR.getDefaultState());
        }
        w.setBlockState(p.down(), BlockInit.LOAMY_SAND.getDefaultState().with(LoamySandBlock.ROOTED, true));
        w.setBlockState(p, BlockInit.RESURRECTION_GRASS.getDefaultState());
        randomTicks(c, p, 4);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 2, "Rooted ground prevented sprouting");
        c.assertTrue(w.getBlockState(p.down()).get(LoamySandBlock.ROOTED), "Root destroyed");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void saltMarsh(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        w.setBlockState(p.down(), Blocks.SAND.getDefaultState());
        w.setBlockState(p, BlockInit.SAND_CRUST.getDefaultState());
        w.setBlockState(p.north().down(), BlockInit.TOXIC_SEWAGE.getDefaultState());
        randomTicks(c, p, 1);
        c.assertTrue(w.getBlockState(p.down()).isOf(BlockInit.SALINE_SAND), "No salt deposit");
        w.setBlockState(p, BlockInit.GLASSWORT.getDefaultState());
        randomTicks(c, p, 5);
        c.assertTrue(w.getBlockState(p).get(Properties.AGE_3) == 3, "No glasswort");
        c.assertTrue(w.getBlockState(p.down()).isOf(BlockInit.SALINE_SAND), "Flushed in sewage");
        w.setBlockState(p.north().down(), Blocks.WATER.getDefaultState());
        randomTicks(c, p, 1);
        c.assertTrue(w.getBlockState(p.down()).isOf(Blocks.SAND), "No flushing");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void seedBank(TestContext context) {
        var player = context.createMockPlayer(net.minecraft.world.GameMode.SURVIVAL);
        var guide = ItemInit.PLANT_GUIDE.getDefaultStack();
        player.setStackInHand(Hand.OFF_HAND, guide);
        new PlantGuide.Take(false, 0, true).apply(player);
        new PlantGuide.Take(true, -1, true).apply(player);
        for (int i = 0; i < ItemInit.SEEDS.size(); i++) {
            var seed = ItemInit.SEEDS.get(i);
            context.assertTrue(PlantGuide.remaining(guide, seed) == 10, "Initial stock");
            new PlantGuide.Take(true, i, false).apply(player);
            context.assertTrue(PlantGuide.remaining(guide.copy(), seed) == 9, "Partial withdrawal");
            new PlantGuide.Take(true, i, true).apply(player);
            new PlantGuide.Take(true, i, true).apply(player);
            context.assertTrue(player.getInventory().count(seed) == 10 && PlantGuide.remaining(guide, seed) == 0, "Stock limit");
        }
        var fresh = ItemInit.PLANT_GUIDE.getDefaultStack();
        player.setStackInHand(Hand.OFF_HAND, fresh);
        for (int i = 0; i < 36; i++) player.getInventory().setStack(i, new ItemStack(Items.STONE, 64));
        new PlantGuide.Take(true, 0, true).apply(player);
        context.assertTrue(PlantGuide.remaining(fresh, ItemInit.SEEDS.getFirst()) == 10, "Full inventory");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void terrain(TestContext context) {
        var registries = context.getWorld().getRegistryManager();
        context.assertTrue(registries.get(RegistryKeys.CHUNK_GENERATOR_SETTINGS)
                .containsId(AlkimiCraft.id("the_dry_noise")), "Missing dry noise settings");
        context.assertTrue(registries.get(RegistryKeys.BIOME).containsId(AlkimiCraft.id("gobi")), "Missing Gobi");
        long recipeCount = context.getWorld().getRecipeManager().values().stream()
                .filter(entry -> entry.id().getNamespace().equals(AlkimiCraft.MOD_ID)).count();
        context.assertTrue(recipeCount == 75, "Expected 75 recipes, got " + recipeCount);
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void desertLandforms(TestContext context) {
        var registries = context.getWorld().getRegistryManager();
        var features = registries.get(RegistryKeys.PLACED_FEATURE);
        var rock = features.get(AlkimiCraft.id("mushroom_rock"));
        context.assertTrue(rock != null, "Missing mushroom rock");
        var biomes = registries.get(RegistryKeys.BIOME);
        for (var id : biomes.getIds()) {
            var settings = biomes.get(id).getGenerationSettings();
            boolean yardang = id.equals(AlkimiCraft.id("wind_erosion_land"));
            context.assertTrue(settings.isFeatureAllowed(rock) == yardang, "Mushroom rock placement in " + id);
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void barrel(TestContext context) {
        var pos = new BlockPos(1, 1, 1);
        context.setBlockState(pos, BlockInit.WOODEN_BARREL_WATER.getDefaultState().with(LeveledBarrel.LEVEL, 2));
        var barrel = (WoodenBarrelEntity) context.getBlockEntity(pos);
        barrel.setStack(1, new ItemStack(Items.BONE_MEAL));
        barrel.setStack(2, new ItemStack(ItemInit.BARREN_LOAM));
        barrel.setStack(4, new ItemStack(Items.DIRT, 64));
        context.runAtTick(45, () -> {
            context.assertTrue(!barrel.getStack(1).isEmpty(), "Full output consumed ingredients");
            barrel.setStack(4, new ItemStack(Items.DIRT, 63));
        });
        context.runAtTick(90, () -> {
            context.assertTrue(barrel.getStack(4).getCount() == 64, "Failed to mix dirt");
            context.assertTrue(barrel.getStack(1).isEmpty() && barrel.getStack(2).isEmpty(), "Ingredients remain");
            context.assertTrue(context.getBlockState(pos).get(LeveledBarrel.LEVEL) == 1, "Wrong water level");
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lastWaterLevel(TestContext context) {
        var pos = new BlockPos(1, 1, 1);
        context.setBlockState(pos, BlockInit.WOODEN_BARREL_WATER);
        var barrel = (WoodenBarrelEntity) context.getBlockEntity(pos);
        barrel.setStack(0, new ItemStack(ItemInit.PENCIL_PLANT_PLANKS, 2));
        context.runAtTick(45, () -> {
            var empty = (WoodenBarrelEntity) context.getBlockEntity(pos);
            context.assertTrue(context.getBlockState(pos).isOf(BlockInit.WOODEN_BARREL), "Barrel did not empty");
            context.assertTrue(empty.getStack(0).getCount() == 1, "Lost leftover input");
            context.assertTrue(empty.getStack(4).isOf(ItemInit.DETOXIFIED_PENCIL_PLANT_PLANKS), "Lost output");
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void reedsPurifySewage(TestContext context) {
        var pos = new BlockPos(1, 1, 1);
        context.setBlockState(pos.down(), Blocks.SAND);
        var reeds = BlockInit.BLOCK_REED.getDefaultState();
        context.setBlockState(pos, reeds.with(BlockProperties.fluidLogged, LoggableFluidsEnum.TOXIC_SEWAGE));
        context.setBlockState(pos.up(), reeds);
        context.setBlockState(pos.up(2), reeds);
        context.assertTrue(context.getBlockState(pos).getFluidState().isOf(FluidInit.TOXIC_SEWAGE_STILL),
                "Missing sewage before purification");
        BlockInit.BLOCK_REED.randomTick(reeds, context.getWorld(), context.getAbsolutePos(pos.up(2)),
                context.getWorld().getRandom());
        context.assertTrue(context.getBlockState(pos).getFluidState().isOf(Fluids.WATER), "Reeds did not purify water");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void sewageBucket(TestContext context) {
        var pos = new BlockPos(1, 1, 1);
        var world = context.getWorld();
        var absolute = context.getAbsolutePos(pos);
        for (var block : java.util.List.of(BlockInit.POROUS_STONE, BlockInit.IRON_COBBLESTONE, Blocks.OAK_FENCE)) {
            context.setBlockState(pos, block);
            var bucket = (BucketItem) ItemInit.TOXIC_SEWAGE_BUCKET;
            context.assertTrue(bucket.placeFluid(null, world, absolute, null), "Bucket placement failed");
            var logged = context.getBlockState(pos);
            context.assertTrue(logged.isOf(block) && logged.getFluidState().isOf(FluidInit.TOXIC_SEWAGE_STILL),
                    "Lost host block or sewage");
            var drained = ((FluidDrainable) block).tryDrainFluid(null, world, absolute, logged);
            context.assertTrue(drained.isOf(bucket) && context.getBlockState(pos).getFluidState().isEmpty(),
                    "Sewage did not drain correctly");
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void packingSurvivesSave(TestContext context) {
        var pos = new BlockPos(1, 1, 1);
        var world = context.getWorld();
        context.setBlockState(pos, BlockInit.PACKING_TABLE);
        var table = (PackingTableBlockEntity) context.getBlockEntity(pos);
        table.addItem(new ItemStack(Items.STICK, 64));
        var data = table.createNbt(world.getRegistryManager());
        var restored = new PackingTableBlockEntity(context.getAbsolutePos(pos), context.getBlockState(pos));
        restored.setWorld(world);
        restored.read(data, world.getRegistryManager());
        restored.addItem(ItemStack.EMPTY);
        context.assertTrue(restored.getItemsWaitingPacked().getFirst().isOf(ItemInit.PACKED_STICKS),
                "Saved sticks could not be packed");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void coppoise(TestContext context) {
        var pos = new BlockPos(1, 1, 1);
        var mob = context.spawnEntity(EntityInit.COPPOISE, pos);
        mob.setHealth(9);
        mob.setBreedingAge(-1000);
        var bag = mob.getBagItem();
        mob.copyDataToStack(bag);
        mob.discard();
        CreatureInBag.spawnEntity(context.getWorld(), EntityInit.COPPOISE, bag, context.getAbsolutePos(pos));
        var found = context.getWorld().getEntitiesByType(EntityInit.COPPOISE,
                new net.minecraft.util.math.Box(context.getAbsolutePos(pos)).expand(2), entity -> entity.isAlive());
        context.assertTrue(bag.isEmpty() && found.size() == 1 && found.getFirst().isBaby()
                && found.getFirst().getHealth() == 9, "Coppoise data did not survive capture");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void ashAndCooking(TestContext context) {
        var pos = new BlockPos(1, 1, 1);
        context.setBlockState(pos, BlockInit.TIPI_FIRE.getDefaultState().with(Properties.LIT, true));
        var fire = (TipiFireEntity) context.getBlockEntity(pos);
        var potato = new ItemStack(Items.POTATO);
        context.assertTrue(fire.getRecipeFor(potato).isPresent(), "Campfire recipe not found");
        fire.addItem(potato, 3);
        fire.addBurningItem(new ItemStack(Items.STICK), 3);
        context.runAtTick(8, () -> {
            context.assertTrue(fire.getItemsBeingCooked().get(0).isEmpty(), "Food was not cooked");
            context.assertTrue(fire.getItemsBeingCooked().get(4).isOf(ItemInit.PLANT_ASH), "No plant ash");
            var world = context.getWorld();
            var fillable = (net.minecraft.block.FluidFillable) BlockInit.TIPI_FIRE;
            fillable.tryFillWithFluid(world, context.getAbsolutePos(pos), context.getBlockState(pos), Fluids.WATER.getStill(false));
            context.assertTrue(!context.getBlockState(pos).get(Properties.LIT), "Fire kept burning under water");
            context.complete();
        });
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void poplarGrowth(TestContext context) {
        var world = context.getWorld();
        var origin = context.getAbsolutePos(new BlockPos(3, 25, 3));
        var random = net.minecraft.util.math.random.Random.create(1066L);
        for (var pos : BlockPos.iterate(origin.add(-5, 0, -5), origin.add(5, 0, 5))) {
            world.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
            world.setBlockState(pos, Blocks.SAND.getDefaultState());
        }
        world.setBlockState(origin, BlockInit.LOAMY_SAND.getDefaultState());
        var sapling = BlockInit.DESERT_POPLAR_SAPLING.getDefaultState().with(Properties.STAGE, 1).with(Properties.AGE_7, 7);
        world.setBlockState(origin.up(), sapling);
        context.assertTrue(StructureInit.DESERT_POPLAR.generate(world, world.getChunkManager().getChunkGenerator(),
                origin.up(), sapling, random), "Poplar did not grow");
        context.assertTrue(world.getBlockState(origin.up()).isOf(BlockInit.DESERT_POPLAR_LOG), "Missing trunk");
        for (int step = 0; step <= 16; step++) {
            var core = world.getBlockState(origin);
            context.assertTrue(core.isOf(BlockInit.POPLAR_ROOT), "Missing root core");
            int count = 0;
            for (var pos : BlockPos.iterate(origin.add(-5, 0, -5), origin.add(5, 0, 5))) {
                if (pos.equals(origin)) continue;
                var soil = world.getBlockState(pos);
                if (soil.isOf(Blocks.SAND)) continue;
                context.assertTrue(soil.isOf(BlockInit.LOAMY_SAND) && soil.get(LoamySandBlock.ROOTED)
                        && !soil.hasRandomTicks() && pos.getSquaredDistance(origin) <= 16, "Invalid root at " + pos);
                count++;
            }
            context.assertTrue(count == Math.min(step, 15) && core.get(Properties.AGE_15) == count,
                    "Unexpected root count " + count + " after " + step);
            context.assertTrue(core.hasRandomTicks() == (step < 15), "Incorrect maturity");
            BlockInit.POPLAR_ROOT.randomTick(core, world, origin, random);
        }
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void poplarBarriers(TestContext context) {
        var world = context.getWorld();
        var origin = context.getAbsolutePos(new BlockPos(1, 2, 1));
        var core = BlockInit.POPLAR_ROOT.getDefaultState();
        world.setBlockState(origin, core);
        world.setBlockState(origin.up(), BlockInit.STRIPPED_DESERT_POPLAR_LOG.getDefaultState());
        for (int i = 1; i <= 5; i++) {
            world.setBlockState(origin.east(i).down(), Blocks.STONE.getDefaultState());
            world.setBlockState(origin.east(i), Blocks.SAND.getDefaultState());
        }
        world.setBlockState(origin.east(), Blocks.STONE.getDefaultState());
        BlockInit.POPLAR_ROOT.randomTick(core, world, origin, world.random);
        context.assertTrue(world.getBlockState(origin).equals(core) && world.getBlockState(origin.east(2)).isOf(Blocks.SAND),
                "Root jumped a barrier");
        world.setBlockState(origin.east(), Blocks.SAND.getDefaultState());
        for (int i = 0; i < 5; i++) {
            BlockInit.POPLAR_ROOT.randomTick(world.getBlockState(origin), world, origin, world.random);
        }
        context.assertTrue(world.getBlockState(origin.east(4)).isOf(BlockInit.LOAMY_SAND)
                && world.getBlockState(origin.east(5)).isOf(Blocks.SAND), "Radius ignored");
        world.setBlockState(origin.east(2), Blocks.STONE.getDefaultState());
        context.assertTrue(!world.getBlockState(origin.east()).get(Properties.EAST)
                && !world.getBlockState(origin.east(3)).get(Properties.WEST), "Dangling branch after digging");
        world.setBlockState(origin.east(2), BlockInit.POPLAR_ROOT.getDefaultState());
        world.setBlockState(origin.east(3), Blocks.SAND.getDefaultState());
        BlockInit.POPLAR_ROOT.randomTick(world.getBlockState(origin), world, origin, world.random);
        context.assertTrue(world.getBlockState(origin.east(3)).isOf(Blocks.SAND), "Crossed another core");
        world.setBlockState(origin.up(), Blocks.AIR.getDefaultState());
        BlockInit.POPLAR_ROOT.randomTick(world.getBlockState(origin), world, origin, world.random);
        context.assertTrue(world.getBlockState(origin).isOf(BlockInit.LOAMY_SAND), "Felled tree kept growing");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void poplarTaproot(TestContext context) {
        var world = context.getWorld();
        var origin = context.getAbsolutePos(new BlockPos(3, 12, 3));
        var random = net.minecraft.util.math.random.Random.create(421L);
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                var column = origin.add(x, 0, z);
                world.setBlockState(column.down(5), Blocks.STONE.getDefaultState());
                for (int depth = 4; depth >= 0; depth--) {
                    world.setBlockState(column.down(depth), Blocks.SAND.getDefaultState());
                }
            }
        }
        world.setBlockState(origin, BlockInit.POPLAR_ROOT.getDefaultState());
        world.setBlockState(origin.up(), BlockInit.DESERT_POPLAR_LOG.getDefaultState());
        for (int n = 1; n <= 15; n++) {
            BlockInit.POPLAR_ROOT.randomTick(world.getBlockState(origin), world, origin, random);
            if (n == 1) {
                context.assertTrue(world.getBlockState(origin.down()).get(Properties.UP), "No taproot");
            }
        }
        int surface = 0, lateral = 0, total = 0;
        for (var pos : BlockPos.iterate(origin.add(-3, -4, -3), origin.add(3, 0, 3))) {
            var soil = world.getBlockState(pos);
            if (!soil.isOf(BlockInit.LOAMY_SAND)) continue;
            int depth = origin.getY() - pos.getY();
            context.assertTrue(depth <= 3 && pos.getSquaredDistance(origin) <= 16, "Root exceeded 3D bounds");
            if (depth == 0) surface++;
            else if (!pos.equals(origin.down(depth))) lateral++;
            total++;
        }
        context.assertTrue(surface > 0 && lateral > 0 && total == 15, "Missing lateral branches");
        context.assertTrue(world.getBlockState(origin.down(3)).get(Properties.UP), "Shallow taproot");
        world.setBlockState(origin.down(2), Blocks.STONE.getDefaultState());
        context.assertTrue(!world.getBlockState(origin.down()).get(Properties.DOWN)
                && !world.getBlockState(origin.down(3)).get(Properties.UP), "Severed taproot stayed connected");
        context.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hoeRemovesRootsOnly(TestContext context) {
        var world = context.getWorld();
        var core = context.getAbsolutePos(new BlockPos(1, 3, 1));
        var soil = core.east();
        var player = context.createMockPlayer(net.minecraft.world.GameMode.SURVIVAL);
        var hand = net.minecraft.util.Hand.MAIN_HAND;
        var hoe = new ItemStack(Items.IRON_HOE);
        player.setStackInHand(hand, hoe);
        world.setBlockState(core, BlockInit.POPLAR_ROOT.getDefaultState());
        world.setBlockState(core.up(), BlockInit.DESERT_POPLAR_LOG.getDefaultState());
        world.setBlockState(soil, Blocks.SAND.getDefaultState());
        world.setBlockState(soil.east(), Blocks.SAND.getDefaultState());
        for (int i = 0; i < 2; i++) {
            BlockInit.POPLAR_ROOT.randomTick(world.getBlockState(core), world, core, world.random);
        }
        context.assertTrue(world.getBlockState(soil).get(LoamySandBlock.ROOTED), "Sand never rooted");
        for (var pos : java.util.List.of(soil, core)) {
            var hit = new net.minecraft.util.hit.BlockHitResult(pos.toCenterPos(), net.minecraft.util.math.Direction.NORTH, pos, false);
            var state = world.getBlockState(pos);
            state.onUseWithItem(new ItemStack(Items.IRON_AXE), world, player, hand, hit);
            context.assertTrue(world.getBlockState(pos) == state, "Wrong tool removed roots");
            state.onUseWithItem(hoe, world, player, hand, hit);
            context.assertTrue(world.getBlockState(pos) == BlockInit.LOAMY_SAND.getDefaultState(), "Soil lost or still rooted");
            world.getBlockState(pos).onUseWithItem(hoe, world, player, hand, hit);
        }
        context.assertTrue(hoe.getDamage() == 2, "Incorrect durability cost");
        context.assertTrue(world.getBlockState(soil.east()).get(LoamySandBlock.ROOTED)
                && !world.getBlockState(soil.east()).get(Properties.WEST), "Adjacent roots not detached");
        context.assertTrue(world.getBlockState(core.up()).isOf(BlockInit.DESERT_POPLAR_LOG), "Trunk removed");
        context.complete();
    }
}
