package net.thenotfish.alkimicraft.weather;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.block.Blocks;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.thenotfish.alkimicraft.blocks.PlumeHarvest;
import net.minecraft.block.Block;
import net.minecraft.item.Items;
import net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel;
import net.thenotfish.alkimicraft.items.WoodenBucket;
import net.thenotfish.alkimicraft.items.DewBowl;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.minecraft.world.GameRules;
import net.minecraft.world.Heightmap;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.PlantGuide;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Isolated integrated world only. Dig in generated ash and take all propagules
 * from a single unmodified book. Sprint real server ticks, never inject water,
 * force a shower, or advance a plant by hand during survival. The final
 * regional fixture is separate and uses mature plants. */
public final class FirstRainTrial {
    private static final Logger LOG = LoggerFactory.getLogger("FirstRainTrial");
    private final List<BlockPos> patch = new ArrayList<>();
    private final List<BlockPos> bells = new ArrayList<>();
    private ServerPlayerEntity player;
    private BlockPos center, pit, bud, rockBed;
    private boolean stoneRouteComplete;
    public static final boolean REAL_TIME = Boolean.getBoolean("alkimicraft.realTimeRain");
    private BlockPos collector;
    private ItemStack bucket;
    // This rain fixture isolates gathering. The separate woodland test crafts the equipment.
    private ItemStack bowl = net.minecraft.item.Items.BOWL.getDefaultStack();
    private int sticks, ash, dug, lastLevel;
    private boolean seen, deposited, inspected;

    // With night-only uptake, the same eight stems can take several nights
    // to supply three bowls. Keep the bounds in loaded Minecraft days.
    private static final int OPENING_LIMIT = 12 * 24000;
    private long start;
    private int stage;
    private volatile String frame;

    public String frame() { return frame; }

    private static void check(boolean ok, String failure) {
        if (!ok) throw new AssertionError(failure);
    }

    private static BlockHitResult hit(BlockPos p) {
        return new BlockHitResult(Vec3d.ofBottomCenter(p), Direction.UP, p.down(), false);
    }

    private void sow(Item type, BlockPos p) {
        var inventory = player.getInventory();
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        new PlantGuide.Take(true, ItemInit.SEEDS.indexOf(type), false).apply(player);
        int slot = inventory.getSlotWithStack(type.getDefaultStack());
        check(slot >= 0, "Book did not supply " + type);
        player.setStackInHand(Hand.MAIN_HAND, inventory.removeStack(slot, 1));
        var item = player.getMainHandStack();
        item.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit(p)));
        check(item.isEmpty(), "Failed to sow " + type + " at " + p + " on " + player.getWorld().getBlockState(p.down()));
    }

    private static int surface(ServerWorld world, int x, int z) {
        world.getChunk(x >> 4, z >> 4);
        // Measure the solid bed under a removable handful. Leave plants and roots out of the plot.
        var top = world.getTopPosition(Heightmap.Type.WORLD_SURFACE, new BlockPos(x, 0, z));
        return world.getBlockState(top.down()).isOf(BlockInit.LOOSE_ASH) ? top.getY() - 1 : top.getY();
    }

    private static BlockPos findSite(ServerWorld world, BlockPos earlierPlot) {
        // The second smoke seed samples an off-grid site in negative coordinates.
        int offset = world.getSeed() == 1066L ? 0 : -6;
        for (int k = 0; k < 32; k++) {
            int x = offset + (k % 2 == 0 ? k : -k - 1) * 8;
            if (Math.abs(x - earlierPlot.getX()) < 64 && Math.abs(offset - earlierPlot.getZ()) < 64) continue;
            int y = surface(world, x, offset);
            if (y < 63 || y > 78) continue;
            boolean usable = true;
            for (int i = -3; i <= 4; i++) {
                for (int j = offset - 5; j <= offset + 4; j++) {
                    int height = surface(world, x + i, j);
                    if (height < y - 1 || height > y + 2
                            || !world.getBlockState(new BlockPos(x + i, height - 1, j)).isOf(BlockInit.ASH_BLOCK))
                        usable = false;
                }
            }
            var floor = new BlockPos(x + 4, y - 2, offset + 3);
            while (world.getBlockState(floor).isOf(BlockInit.ASH_BLOCK)) floor = floor.down();
            if (usable && world.getBlockState(floor).isOf(Blocks.STONE)
                    && world.getBlockState(floor.down()).isFullCube(world, floor.down())
                    && world.getBlockState(new BlockPos(x, y - 3, offset)).isOf(BlockInit.ASH_BLOCK))
                return new BlockPos(x, y - 1, offset);
        }
        throw new AssertionError("No ash outcrop for the trial");
    }

    public void begin(ServerPlayerEntity entrant, BlockPos earlierPlot) {
        var world = entrant.getServerWorld();
        check(world.getRegistryKey() == AlkimiCraft.WORLD_KEY, "Wrong dimension");
        world.getGameRules().get(GameRules.RANDOM_TICK_SPEED).set(3, world.getServer());
        center = findSite(world, earlierPlot);
        pit = center.down();
        bud = center.west(2);
        // Level a shallow hollow. The undisturbed western bank provides shelter.
        for (int i = -2; i <= 4; i++) {
            for (int j = -5; j <= 4; j++) {
                var pos = center.add(i, 0, j);
                int top = surface(world, pos.getX(), pos.getZ());
                var pile = pos.withY(top);
                if (world.getBlockState(pile).isOf(BlockInit.LOOSE_ASH)) world.breakBlock(pile, false);
                for (int y = top - 1; y >= center.getY(); y--) {
                    var target = pos.withY(y);
                    check(world.getBlockState(target).isOf(BlockInit.ASH_BLOCK), "Not ash");
                    if (sticks < 5 || ash < 2) {
                        dug++;
                        for (var drop : Block.getDroppedStacks(world.getBlockState(target), world, target,
                                null, entrant, ItemStack.EMPTY)) {
                            if (drop.isOf(Items.STICK)) sticks += drop.getCount();
                            if (drop.isOf(ItemInit.ASH)) ash += drop.getCount();
                        }
                    }
                    world.breakBlock(target, false);
                }
            }
        }
        world.breakBlock(pit, false);
        player = entrant;
        player.teleport(world, center.getX() + 2.7, center.getY(), center.getZ() - 2.5, java.util.Set.of(), 44, 24);
        player.changeGameMode(GameMode.SURVIVAL);
        if (REAL_TIME) {
            check(player.getMainHandStack().isOf(ItemInit.PLANT_GUIDE), "Missing starter book");
            player.setStackInHand(Hand.OFF_HAND, player.getMainHandStack());
        } else {
            player.getInventory().clear();
            player.setStackInHand(Hand.OFF_HAND, ItemInit.PLANT_GUIDE.getDefaultStack());
        }
        LOG.info("ASH_DROPS {} blocks gave {} sticks and {} ash", dug, sticks, ash);
        collector = center.add(2, 0, 1);
        bucket = ItemInit.WOODEN_BUCKET.getDefaultStack();
        player.setStackInHand(Hand.MAIN_HAND, ItemInit.WOODEN_BARREL.getDefaultStack());
        player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit(collector)));
        check(world.getBlockState(collector).isOf(BlockInit.WOODEN_BARREL), "Barrel placement failed");
        // Independent mineral route outside both the pool and the bud's shelter.
        rockBed = center.add(4, 0, 3);
        while (world.getBlockState(rockBed.down()).isOf(BlockInit.ASH_BLOCK)) {
            rockBed = rockBed.down();
            world.breakBlock(rockBed, false);
        }
        check(world.getBlockState(rockBed.down()).isOf(Blocks.STONE), "Missing exposed stone");
        sow(ItemInit.ROCK_LICHEN_SPORES, rockBed);
        sow(ItemInit.EMBERBUD, bud);
        sow(ItemInit.CINDERMOSS, pit);
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (i == 0 && j == 0) continue;
                var pos = center.add(i, 0, j);
                sow(ItemInit.CINDERMOSS, pos);
                patch.add(pos);
            }
        }
        check(!DryClimate.basin(world, pit), "Moss was mistaken for a basin");
        start = world.getTime();
        LOG.info("DRY_START {} at {} wind {} climate {}", center, start, AshWind.strength(world, bud),
                DryClimate.get(world).report(world, center));
        if (!REAL_TIME) world.getServer().getTickManager().startSprint(OPENING_LIMIT + 100);
    }

    private void capture(ServerWorld world, String name) {
        if (!REAL_TIME) world.getServer().getTickManager().stopSprinting();
        if (name.equals("soot-dew")) {
            player.teleport(world, center.getX() + 1.5, center.getY(), center.getZ() - 2.35, java.util.Set.of(), 23, 26);
            emptyHand();
            player.setSneaking(true);
            var p = ripe(world).getFirst();
            world.getBlockState(p).onUse(world, player, new BlockHitResult(Vec3d.ofCenter(p), Direction.UP, p, false));
            player.setSneaking(false);
        }
        if (name.equals("collector")) {
            player.teleport(world, center.getX() + 2.5, center.getY(), center.getZ() - .6, java.util.Set.of(), 0, 22);
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            ((AbstractWoodenBarrel) BlockInit.WOODEN_BARREL_SEWAGE).onUseWithItem(ItemStack.EMPTY,
                    world.getBlockState(collector), world, collector, player, Hand.MAIN_HAND, hit(collector.up()));
        }
        if (name.equals("second-pool"))
            player.teleport(world, center.getX() + 1.5, center.getY(), center.getZ() - 1.85, java.util.Set.of(), 0, 34);
        if (name.equals("first-pour"))
            player.teleport(world, center.getX() + 1.8, center.getY(), center.getZ() - .85, java.util.Set.of(), 45, 45);
        if (name.equals("first-water") || name.equals("first-dew"))
            player.teleport(world, center.getX() + 2.7, center.getY(), center.getZ() - 2.5, java.util.Set.of(), 42, 18);
        LOG.info("Field observation {} at {} s, {}", name, (world.getTime() - start) / 20,
                DryClimate.get(world).report(world, center));
        frame = name;
    }

    private void lift(ServerWorld world, BlockPos p) {
        player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        world.getBlockState(p).onUse(world, player, new BlockHitResult(Vec3d.ofCenter(p), Direction.UP, p, false));
        check(world.isAir(p) && world.getBlockState(p.down()).isOf(Blocks.SAND), "Moss did not yield sand");
    }

    private List<BlockPos> ripe(ServerWorld w) {
        return patch.stream().filter(p -> w.getBlockState(p).get(PlumeDew.BEADS) == 6).toList();
    }

    // Moss lifted from the sand can be picked up while the screenshot is being saved.
    // Stow it just as a player would, without destroying the stack or awarding a drop.
    private void emptyHand() {
        var inventory = player.getInventory();
        if (player.getMainHandStack().isEmpty()) return;
        int free = inventory.getEmptySlot();
        check(free >= 0, "No free slot for a picked-up item");
        inventory.setStack(free, inventory.removeStack(inventory.selectedSlot));
    }

    public void resume() {
        var world = player.getServerWorld();
        if (stage == 1 && "collector".equals(frame)) {
            inspected = true;
        } else if (stage == 1 && "soot-dew".equals(frame)) {
            emptyHand();
            var book = player.getOffHandStack();
            player.setStackInHand(Hand.OFF_HAND, bowl);
            for (var p : ripe(world)) {
                if (DewBowl.amount(player.getOffHandStack()) == DewBowl.CAPACITY) break;
                bowl = player.getOffHandStack();
                player.setStackInHand(Hand.OFF_HAND, ItemStack.EMPTY);
                player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                var harvest = new PlumeHarvest();
                for (int tick = 0; tick < PlumeHarvest.HAND_TICKS; tick++) harvest.advance(player, p);
                player.setStackInHand(Hand.OFF_HAND, bowl);
                check(world.getBlockState(p).get(Properties.AGE_3) == 2, "Harvest failed");
                emptyHand();
                int before = DewBowl.amount(player.getOffHandStack());
                PressTrial.cycle(player, collector.east());
                check(DewBowl.amount(player.getOffHandStack()) == before + 1, "Press failed");
            }
            bowl = player.getOffHandStack();
            player.setStackInHand(Hand.OFF_HAND, book);
            if (DewBowl.amount(bowl) == DewBowl.CAPACITY) {
                player.setStackInHand(Hand.MAIN_HAND, bowl);
                var barrel = world.getBlockState(collector);
                barrel.onUseWithItem(bowl, world, player, Hand.MAIN_HAND, hit(collector.up()));
                bowl = player.getMainHandStack();
                check(bowl.isOf(net.minecraft.item.Items.BOWL) && DewBowl.amount(bowl) == 0, "Dew transfer");
                deposited = AbstractWoodenBarrel.getLevel(world.getBlockState(collector)) == 3;
            }
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
        } else if (stage == 1) {
            lift(world, pit);
            world.setBlockState(pit.down(2), BlockInit.DESERT_POPLAR_PLANKS.getDefaultState());
            check(DryClimate.basin(world, pit), "Lined sand basin rejected");
            world.setBlockState(pit.up(3), Blocks.GLASS.getDefaultState());
            check(!DryClimate.basin(world, pit), "Glass roof let rain through");
            world.removeBlock(pit.up(3), false);
            check(DryClimate.basin(world, pit), "Removing the roof did not reopen the basin");
            for (var p : patch) {
                lift(world, p);
                sow(ItemInit.PLUMEGRASS, p);
            }
        } else if (stage == 2) {
            check(world.getFluidState(pit).isOf(FluidInit.TOXIC_SEWAGE_STILL), "Polluted water vanished");
            sow(ItemInit.REED_SEEDS, pit);
            check(world.getFluidState(pit).isOf(FluidInit.TOXIC_SEWAGE_STILL), "Reed purified too early");
        } else if (stage == 3) {
            for (var dir : Direction.Type.HORIZONTAL) {
                var p = center.offset(dir);
                check(world.getBlockState(p).isOf(BlockInit.PLUMEGRASS), "Missing grass on the bank");
                world.breakBlock(p, false, player);
                sow(ItemInit.FROSTBELL, p);
                bells.add(p);
            }
        } else if (stage == 4) {
            for (var p : bells) {
                if (player.getMainHandStack().isOf(ItemInit.DEWDROP))
                    player.getInventory().selectedSlot = (player.getInventory().selectedSlot + 1) % 9;
                player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
                world.getBlockState(p).onUse(world, player,
                        new BlockHitResult(Vec3d.ofCenter(p), Direction.UP, p, false));
                check(world.getBlockState(p).get(Properties.AGE_3) == 1, "Bell did not reset");
            }
            var inventory = player.getInventory();
            int slot = inventory.getSlotWithStack(ItemInit.DEWDROP.getDefaultStack());
            check(slot >= 0 && inventory.getStack(slot).getCount() == 4, "Four bells did not yield four drops");
            // Move a patch of sand to the bottom of a second pit.
            var second = pit.east(2);
            var sand = pit.add(-1, 0, 1);
            check(world.getBlockState(sand).isOf(Blocks.SAND), "No sand to carry");
            world.breakBlock(sand.up(), false);
            world.breakBlock(sand, false);
            world.breakBlock(second.up(), false);
            var spoil = world.getBlockState(second).getBlock().getDefaultState();
            world.breakBlock(second, false);
            world.setBlockState(sand, spoil);
            world.setBlockState(second.down(2), BlockInit.DESERT_POPLAR_PLANKS.getDefaultState());
            world.setBlockState(second.down(), Blocks.SAND.getDefaultState());
            check(DryClimate.basin(world, second), "Bad second pool");
            player.setStackInHand(Hand.MAIN_HAND, inventory.removeStack(slot, 3));
            player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit(second)));
            check(world.isAir(second) && player.getMainHandStack().getCount() == 3, "Partial stack irrigated or lost");
            inventory.getStack(slot).increment(player.getMainHandStack().getCount());
            player.setStackInHand(Hand.MAIN_HAND, ItemStack.EMPTY);
            player.setStackInHand(Hand.MAIN_HAND, inventory.removeStack(slot, 4));
            player.getMainHandStack().useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit(second)));
            check(player.getMainHandStack().isEmpty() && world.getFluidState(second).isOf(Fluids.WATER),
                    "Four drops failed to irrigate the second pool");
            LOG.info("FROSTBELL_PASS: collected dew and irrigated a new pool");
            stage++;
            capture(world, "second-pool");
            return;
        } else if (stage == 5) {
            // Independent, controlled garden after survival. Exercise the actual client rain field.
            center = new BlockPos(168, 96, 168);
            player.changeGameMode(GameMode.CREATIVE);
            player.getAbilities().flying = true;
            player.sendAbilitiesUpdate();
            player.teleport(world, 168.5, 97.7, 164.5, java.util.Set.of(), 0, 26);
            for (int x = -7; x <= 7; x++) {
                for (int z = -7; z <= 7; z++) {
                    var p = center.add(x, 0, z);
                    world.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
                    boolean inside = Math.abs(x) <= 4 && Math.abs(z) <= 4;
                    world.setBlockState(p.down(), (inside ? BlockInit.LOAMY_SAND : Blocks.SAND).getDefaultState());
                    if (inside && !p.equals(center)) world.setBlockState(p, RegimeTrial.canopy(x,z));
                }
            }
            world.setBlockState(center, BlockInit.WOODEN_BARREL.getDefaultState());
            pit = center.east(2).down();
            world.removeBlock(pit.up(), false);
            world.setBlockState(pit.down(), Blocks.SAND.getDefaultState());
            world.removeBlock(pit, false);
            check(DryClimate.basin(world, pit), "No sand pit in rain fixture");
            start = world.getTime();
            seen = false;
            LOG.info("REGIONAL_START 79 mature mixed columns, exposed barrel and sand pit");
        }
        frame = null;
        if (!REAL_TIME) world.getServer().getTickManager().startSprint(OPENING_LIMIT + 100);
    }

    public void tick(ServerWorld world) {
        if (player == null || player.getServerWorld() != world || frame != null || stage == 6) return;
        long elapsed = world.getTime() - start;
        if (elapsed % 20 != 0) return;
        var climate = DryClimate.get(world);
        if (stage == 5) {
            check(world.isAir(pit), "Rain filled the sand pit");
            check(elapsed < 6 * 24000, "No regional rain");
            var air = climate.report(world, center);
            if (!seen && air.rain() > .01f) {
                LOG.info("REGIONAL_RAIN at {} s {}", elapsed / 20, air);
                seen = true;
            }
            if (AbstractWoodenBarrel.getLevel(world.getBlockState(center)) == 3 && air.rain() >= .14f
                    && (world.getTimeOfDay() % 24000 < 12200 || elapsed > 30000)) {
                stage++;
                LOG.info("REGIONAL_PASS full barrel, dry pit, {}", air);
                capture(world, "regional-rain");
            }
            return;
        }
        if (elapsed % 2400 == 0)
            LOG.info("Field {} s, {}, pit {}, bud {}", elapsed / 20, climate.report(world, center),
                    world.getBlockState(pit), world.getBlockState(bud));
        check(elapsed < OPENING_LIMIT, "Opening trial stalled at stage " + stage);
        if (!stoneRouteComplete) {
            if (world.getBlockState(rockBed.down()).isOf(Blocks.GRAVEL)
                    && world.getBlockState(rockBed).isOf(BlockInit.ROCK_LICHEN)) {
                LOG.info("Exposed stone became gravel at {} s", elapsed / 20);
                world.breakBlock(rockBed, false, player);
                sow(ItemInit.OCHRE_ROSETTE, rockBed);
            }
            if (world.getBlockState(rockBed.down()).isOf(Blocks.SAND)) {
                check(world.getBlockState(rockBed).isOf(BlockInit.OCHRE_ROSETTE), "No flowering rosette");
                check(world.getBlockState(rockBed).get(Properties.AGE_3) == 3, "Immature rosette changed gravel");
                stoneRouteComplete = true;
                LOG.info("DRY_ROCK_PASS: exposed stone to gravel to sand at {} s", elapsed / 20);
            }
        }
        if (stage == 0 && world.getBlockState(bud).get(Properties.AGE_3) == 3
                && world.getBlockState(pit.down()).isOf(Blocks.SAND)
                && patch.stream().allMatch(p -> world.getBlockState(p.down()).isOf(Blocks.SAND))) {
            check(AshWind.emberScore(world, center) >= 30, "No windbreak across chunk border");
            stage = 1;
            capture(world, "first-moss");
        } else if (stage == 1) {
            check(world.isAir(pit), "Rain filled the sand pit");
            var state = world.getBlockState(collector);
            int level = AbstractWoodenBarrel.getLevel(state);
            check(climate.sample(center).rain() == 0, "Small plot generated rain");
            if (!deposited) {
                check(level < 3, "Free water");
                int count = ripe(world).size();
                if (elapsed % 600 == 0 || (!seen && count > 0))
                    LOG.info("DEW {} s ripe {} {}", elapsed / 20, count, climate.report(world, center));
                if (count > 0) seen = true;
                if (count >= Math.min(6, DewBowl.CAPACITY - DewBowl.amount(bowl))) capture(world, "soot-dew");
                return;
            }
            if (level != lastLevel) {
                lastLevel = level;
                LOG.info("CATCH {} / 3 at {} s, pit {}", level, elapsed / 20, world.getBlockState(pit));
            }
            if (level < 3) return;
            if (!inspected) {
                capture(world, "collector");
                return;
            }
            player.setStackInHand(Hand.MAIN_HAND, bucket);
            ((AbstractWoodenBarrel) state.getBlock()).onUseWithItem(bucket, state, world, collector,
                    player, Hand.MAIN_HAND, hit(collector.up()));
            check(player.getMainHandStack().isOf(ItemInit.SEWAGE_WOODEN_BUCKET)
                    && world.getBlockState(collector).isOf(BlockInit.WOODEN_BARREL), "Failed to draw sewage");
            var filled = (WoodenBucket) player.getMainHandStack().getItem();
            check(filled.placeFluid(player, world, pit, hit(pit)), "Cannot pour sewage");
            player.setStackInHand(Hand.MAIN_HAND, WoodenBucket.getEmptiedStack(player.getMainHandStack(), player));
            check(world.getFluidState(pit).isOf(FluidInit.TOXIC_SEWAGE_STILL), "Not sewage");
            var saved = climate.writeNbt(new NbtCompound(), world.getRegistryManager());
            var restored = DryClimate.read(saved, world.getRegistryManager());
            check(restored.sample(center).equals(climate.sample(center)), "Climate persistence mismatch");
            stage = 2;
            capture(world, "first-pour");
        } else if (stage == 2 && world.getFluidState(pit).isOf(Fluids.WATER)) {
            check(world.getBlockState(pit.up(2)).isOf(BlockInit.BLOCK_REED), "Purified before three reeds");
            stage = 3;
            capture(world, "first-water");
            LOG.info("FIRST_RAIN_PASS: supplied wood equipment, guide and ash at {}, {} s", center, elapsed / 20);
        } else if (stage == 3 && stoneRouteComplete && bells.stream().allMatch(p -> world.getBlockState(p).get(Properties.AGE_3) == 3)) {
            stage = 4;
            capture(world, "first-dew");
        }
    }
}
