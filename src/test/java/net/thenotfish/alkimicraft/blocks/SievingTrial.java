package net.thenotfish.alkimicraft.blocks;

import java.util.List;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.SurfaceClimate;

import static net.minecraft.state.property.Properties.HORIZONTAL_AXIS;

public final class SievingTrial implements FabricGameTest {
    private static final AshWind.Weather EAST = new AshWind.Weather(0, .45f, 0);
    private static final BlockState FRAME = BlockInit.WINNOWER.getDefaultState().with(HORIZONTAL_AXIS, Direction.Axis.X);
    private static final BlockState READY = BlockInit.SIEVE.getDefaultState().with(Sieve.STAGE, Sieve.READY);
    private static final BlockState WINNOWED = READY.with(Sieve.STAGE, Sieve.WINNOWED);
    private static final BlockState NET = BlockInit.DUST_NET.getDefaultState().with(HORIZONTAL_AXIS, Direction.Axis.X);
    private static final BlockState LINED = NET.with(DustNet.LINED, true);

    private static int amount(List<ItemStack> items, Item item) {
        return items.stream().filter(s -> s.isOf(item)).mapToInt(ItemStack::getCount).sum();
    }

    private static int nearby(ServerWorld w, BlockPos p, Item item) {
        return amount(w.getEntitiesByClass(ItemEntity.class, new Box(p).expand(1.5), e -> true)
                .stream().map(ItemEntity::getStack).toList(), item);
    }

    private static void use(ServerWorld w, BlockPos p, PlayerEntity player) {
        var hit = new BlockHitResult(p.toCenterPos(), Direction.UP, p, false);
        var hand = player.getMainHandStack();
        var state = w.getBlockState(p);
        if (hand.isEmpty()) state.onUse(w, player, hit);
        else state.onUseWithItem(hand, w, player, Hand.MAIN_HAND, hit);
    }

    private static void stroke(ServerWorld w, BlockPos tray, PlayerEntity player) {
        BlockInit.SIEVE.stroke(w.getBlockState(tray), w, tray, player);
    }

    private static void recipe(TestContext c, Item out, Item... input) {
        var w = c.getWorld();
        var grid = CraftingRecipeInput.create(2, 2, java.util.Arrays.stream(input).map(Item::getDefaultStack).toList());
        var matches = w.getRecipeManager().getAllMatches(RecipeType.CRAFTING, grid, w);
        c.assertTrue(matches.size() == 1 && matches.getFirst().value().craft(grid, w.getRegistryManager()).isOf(out),
                "Missing or ambiguous recipe for " + out);
        if (out == ItemInit.SIEVE || out == ItemInit.WINNOWER || out == ItemInit.DUST_NET)
            c.assertTrue(!matches.getFirst().value().showNotification(), "Recipe toast for " + out);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void materialsAndRecipes(TestContext c) {
        var w = c.getWorld();
        recipe(c, ItemInit.SIEVE, Items.STICK, Items.STICK, Items.STRING, Items.STRING);
        recipe(c, ItemInit.WINNOWER, ItemInit.BRANCH_BEAM, Items.STRING, ItemInit.BRANCH_POST, ItemInit.BRANCH_POST);
        recipe(c, ItemInit.DUST_NET, Items.STRING, Items.STRING, Items.STICK, Items.STICK);
        recipe(c, ItemInit.SANDY_LOAM, ItemInit.LOAMY_SAND, Items.GRAVEL, ItemInit.PLANT_ASH, ItemInit.PLANT_ASH);
        var wrongSoil = CraftingRecipeInput.create(2, 2, List.of(ItemInit.LOAMY_SAND.getDefaultStack(),
                Items.GRAVEL.getDefaultStack(), ItemInit.ASH.getDefaultStack(), ItemInit.ASH.getDefaultStack()));
        c.assertTrue(w.getRecipeManager().getAllMatches(RecipeType.CRAFTING, wrongSoil, w).isEmpty(),
                "Raw ash bypassed plant ash");
        for (var item : List.of(ItemInit.ASH, ItemInit.FINE_EARTH)) {
            var s = item.getDefaultStack();
            var input = new SingleStackRecipeInput(s);
            c.assertTrue(!AbstractFurnaceBlockEntity.canUseAsFuel(s)
                    && w.getRecipeManager().getFirstMatch(RecipeType.SMELTING, input, w).isEmpty()
                    && w.getRecipeManager().getFirstMatch(RecipeType.BLASTING, input, w).isEmpty(),
                    "Fuel or smelting shortcut for " + item);
        }
        var p = c.getAbsolutePos(new BlockPos(2, 9, 2));
        for (int cleaned = 0; cleaned <= 3; cleaned++) {
            var drops = Block.getDroppedStacks(BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, cleaned),w,p,null);
            c.assertTrue(amount(drops, ItemInit.ASH) >= 1 && amount(drops, ItemInit.ASH) <= 3
                    && amount(drops, ItemInit.PLANT_ASH) == 0, "Wrong ash for cleaned=" + cleaned);
        }
        c.assertTrue(BlockInit.LOOSE_ASH.asItem() == ItemInit.ASH && amount(Block.getDroppedStacks(
                BlockInit.CHARRED_LOG.getDefaultState(), w, p, null), ItemInit.PLANT_ASH) > 0, "Ash sources crossed");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void separateBySize(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 14, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var inventory = player.getInventory();
        var empty = BlockInit.SIEVE.getDefaultState();
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p, empty);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.ASH, Sieve.BATCH - 1));
        use(w,p,player);
        stroke(w,p,player);
        c.assertTrue(w.getBlockState(p).get(Sieve.STAGE) == Sieve.BATCH - 1 && player.getMainHandStack().isEmpty(),
                "Partial load did not settle into the tray");
        player.setStackInHand(Hand.MAIN_HAND, ItemInit.ASH.getDefaultStack());
        use(w,p,player);
        c.assertTrue(player.getMainHandStack().isEmpty() && w.getBlockState(p).get(Sieve.STAGE) == Sieve.BATCH, "Load");
        for (int i = 0; i < 5; i++) use(w,p,player);
        c.assertTrue(w.getBlockState(p).get(Sieve.STAGE) == Sieve.BATCH, "Ordinary clicks advanced a batch");
        for (int stage = Sieve.FALLING; stage <= Sieve.THIN; stage++) {
            stroke(w,p,player);
            use(w,p,player);
            c.assertTrue(w.getBlockState(p).get(Sieve.STAGE) == stage && inventory.isEmpty(), "Interrupted heap " + stage);
        }
        stroke(w,p,player);
        c.assertTrue(w.getBlockState(p).get(Sieve.STAGE) == Sieve.COARSE && inventory.count(ItemInit.PEBBLE) == 0, "Coarse pass");
        player.setSneaking(true);
        use(w,p,player);
        player.setSneaking(false);
        c.assertTrue(w.getBlockState(p) == empty && inventory.count(ItemInit.ASH) == Sieve.BATCH, "Refund before payout");
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.ASH, 2 * Sieve.BATCH));
        use(w,p,player);
        for (int i = 0; i < 10; i++) stroke(w,p,player);
        c.assertTrue(w.getBlockState(p) == READY && inventory.count(ItemInit.ASH) == Sieve.BATCH
                && inventory.count(ItemInit.PEBBLE) == 0, "Holding use spent a second batch or took the pebble");
        player.setStackInHand(Hand.OFF_HAND, Items.SHIELD.getDefaultStack());
        use(w,p,player);
        stroke(w,p,player);
        READY.onUse(w, player, new BlockHitResult(p.toCenterPos(), Direction.UP, p, false));
        c.assertTrue(w.getBlockState(p) == empty && inventory.count(ItemInit.PEBBLE) == 1
                && player.getMainHandStack().getCount() == Sieve.BATCH && player.getOffHandStack().isOf(Items.SHIELD)
                && inventory.count(Items.SAND) == 0 && inventory.count(ItemInit.FINE_EARTH) == 0, "Wrong sieve payout");
        w.setBlockState(p, empty.with(Sieve.STAGE, Sieve.COARSE));
        w.removeBlock(p.down(), false);
        c.assertTrue(w.isAir(p) && nearby(w,p,ItemInit.ASH) == Sieve.BATCH && nearby(w,p,ItemInit.SIEVE) == 1,
                "Missing unfinished batch");
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p, FRAME);
        w.setBlockState(p.up(), READY);
        w.breakBlock(p, true);
        c.assertTrue(w.isAir(p.up()) && nearby(w,p,ItemInit.PEBBLE) == 1 && nearby(w,p,Items.SAND) == 0
                && nearby(w,p,ItemInit.ASH) == Sieve.BATCH && nearby(w,p,ItemInit.WINNOWER) == 1,
                "Dismantling a paired sieve paid the wrong stage");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void interruptedSieveAndOffhand(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 14, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var empty = BlockInit.SIEVE.getDefaultState();
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p, empty);
        var hit = new BlockHitResult(p.toCenterPos(), Direction.UP, p, false);
        player.setStackInHand(Hand.OFF_HAND, new ItemStack(ItemInit.ASH, Sieve.BATCH));
        c.assertTrue(!empty.onUse(w, player, hit).isAccepted(), "Main hand blocked loading from the off hand");
        empty.onUseWithItem(player.getOffHandStack(), w, player, Hand.OFF_HAND, hit);
        stroke(w,p,player);
        c.assertTrue(player.getOffHandStack().isEmpty() && w.getBlockState(p).get(Sieve.STAGE) == Sieve.FALLING,
                "Off-hand load did not start");
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.ASH, 3));
        use(w,p,player);
        c.assertTrue(player.getMainHandStack().getCount() == 3, "Topped up a partly sifted batch");
        w.breakBlock(p,true);
        c.assertTrue(nearby(w,p,ItemInit.ASH) == Sieve.BATCH && nearby(w,p,ItemInit.PEBBLE) == 0,
                "Breaking a shrinking heap did not return exactly one batch");
        w.setBlockState(p,WINNOWED);
        player.setStackInHand(Hand.MAIN_HAND, Items.STONE_AXE.getDefaultStack());
        use(w,p,player);
        c.assertTrue(w.getBlockState(p) == empty && player.getMainHandStack().isOf(Items.STONE_AXE)
                && player.getInventory().count(ItemInit.PEBBLE) == 1, "Held tool blocked pickup");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void netLining(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 20, 3));
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        w.setBlockState(p, NET.with(DustNet.DUST, 1));
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.PLUME_FIBER, 2));
        use(w,p,player);
        c.assertTrue(!w.getBlockState(p).get(DustNet.LINED) && player.getMainHandStack().getCount() == 2,
                "Relabeled ambient ash as soil");
        w.setBlockState(p, NET);
        use(w,p,player);
        use(w,p,player);
        DustNet.collectColumn(w, p, EAST, SurfaceClimate.ASH, () -> 0);
        c.assertTrue(w.getBlockState(p) == LINED && player.getMainHandStack().getCount() == 1, "Lining or mixed dust");
        for (int n = 0; n <= DustNet.CAPACITY; n++) {
            var drops = Block.getDroppedStacks(LINED.with(DustNet.DUST,n),w,p,null);
            c.assertTrue(amount(drops, ItemInit.ASH) == 0 && amount(drops,ItemInit.FINE_EARTH) == n
                    && amount(drops,ItemInit.PLUME_FIBER) == 1 && amount(drops,ItemInit.DUST_NET) == 1,
                    "Lost or mixed lined contents " + drops);
        }
        w.setBlockState(p, LINED.with(DustNet.DUST, 3));
        player.getInventory().selectedSlot = 1;
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.ASH, 7));
        use(w,p,player);
        c.assertTrue(w.getBlockState(p) == LINED && player.getInventory().count(ItemInit.FINE_EARTH) == 3
                && player.getMainHandStack().getCount() == 7, "Take soil without using held ash");
        player.getInventory().selectedSlot = 3;
        player.setSneaking(true);
        use(w,p,player);
        c.assertTrue(w.getBlockState(p) == NET && player.getInventory().count(ItemInit.PLUME_FIBER) == 2, "Take liner");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void crossDraft(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 18, 4));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var inventory = player.getInventory();
        var target = p.east(2);
        for (int i = -2; i <= 3; i++) w.setBlockState(p.east(i).down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p, FRAME);
        w.setBlockState(p.up(), READY);
        w.setBlockState(target, LINED);
        use(w,p,player);
        c.assertTrue(w.getBlockState(p.up()) == READY, "Winnowed outside The Dry");
        player.setSneaking(true);
        use(w,p,player);
        c.assertTrue(w.getBlockState(p) == FRAME.rotate(BlockRotation.CLOCKWISE_90), "Cannot turn frame");
        use(w,p,player);
        player.setSneaking(false);
        Winnower.sift(FRAME,w,p,player,EAST,39,false);
        Winnower.sift(FRAME,w,p,player,EAST,66,false);
        Winnower.sift(FRAME,w,p,player,EAST,45,true);
        Winnower.sift(FRAME,w,p,player,new AshWind.Weather(Math.PI/2,.45f,0),45,false);
        Winnower.sift(FRAME,w,p,player,new AshWind.Weather(Math.PI,.45f,0),45,false);
        w.setBlockState(p.up(2), Blocks.GLASS.getDefaultState());
        Winnower.sift(FRAME,w,p,player,EAST,45,false);
        w.removeBlock(p.up(2),false);
        w.setBlockState(p.east(), Blocks.STONE.getDefaultState());
        Winnower.sift(FRAME,w,p,player,EAST,45,false);
        w.removeBlock(p.east(),false);
        for (var panel : List.of(NET, LINED.with(DustNet.DUST, 4), LINED.cycle(HORIZONTAL_AXIS))) {
            w.setBlockState(target,panel);
            Winnower.sift(FRAME,w,p,player,EAST,45,false);
            c.assertTrue(w.getBlockState(target) == panel, "Used an uncovered, full or sideways panel");
        }
        c.assertTrue(w.getBlockState(p.up()) == READY && inventory.isEmpty(), "A failed attempt consumed the batch");
        w.setBlockState(target,LINED);
        for (int n = 1; n <= 4; n++) {
            w.setBlockState(p.up(), READY);
            Winnower.sift(FRAME,w,p,player,EAST,40,false);
            Winnower.sift(FRAME,w,p,player,EAST,40,false);
            c.assertTrue(w.getBlockState(p.up()) == WINNOWED && w.getBlockState(target).get(DustNet.DUST) == n
                    && inventory.count(Items.SAND) == 0, "The grains left the trays or the net was credited twice");
            inventory.selectedSlot = 5;
            use(w, n % 2 == 0 ? p : p.up(), player);
            c.assertTrue(w.getBlockState(p.up()) == BlockInit.SIEVE.getDefaultState()
                    && w.getBlockState(target).get(DustNet.DUST) == n && inventory.count(ItemInit.PEBBLE) == n
                    && inventory.count(Items.SAND) == 0 && inventory.count(ItemInit.FINE_EARTH) == 0, "Wind pass " + n);
        }
        var diagonal = new AshWind.Weather(-Math.PI/4,.65f,0);
        var far = p.east(3).north(3);
        c.assertTrue(Winnower.downwind(p, diagonal, 3).equals(far), "Diagonal projection");
        w.setBlockState(far.down(),Blocks.STONE.getDefaultState());
        w.setBlockState(far,LINED);
        w.setBlockState(p.up(),READY);
        w.setBlockState(p.east(2).north(), Blocks.STONE.getDefaultState());
        w.setBlockState(p.east().north(2), Blocks.STONE.getDefaultState());
        c.assertTrue(!Winnower.sift(FRAME,w,p,player,diagonal,65,false)
                && w.getBlockState(far) == LINED, "Wind crossed a closed corner");
        w.removeBlock(p.east(2).north(),false);
        Winnower.sift(FRAME,w,p,player,diagonal,65,false);
        c.assertTrue(w.getBlockState(far).get(DustNet.DUST) == 1 && w.getBlockState(p.up()) == WINNOWED,
                "Diagonal carry");
        w.breakBlock(p, true);
        c.assertTrue(nearby(w,p,Items.SAND) == 0 && nearby(w,p,ItemInit.PEBBLE) == 1
                && nearby(w,p,ItemInit.ASH) == 0 && nearby(w,p,ItemInit.FINE_EARTH) == 0,
                "Breaking a winnowed batch returned extra material");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void netAtOutlet(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 19, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        for (var side : Direction.Type.HORIZONTAL) {
            var axis = side.getAxis();
            var frame = FRAME.with(HORIZONTAL_AXIS, axis);
            var wind = new AshWind.Weather(Math.atan2(side.getOffsetZ(), side.getOffsetX()) + .64, .4f, 0);
            var mouth = p.offset(side);
            c.assertTrue(Winnower.channel(wind) == axis && Winnower.outlet(axis, wind) == side
                    && !Winnower.downwind(p, wind, 1).equals(mouth), "Expected an oblique wind towards " + side);
            w.setBlockState(p, frame);
            w.setBlockState(p.up(), READY);
            w.setBlockState(mouth.down(), Blocks.STONE.getDefaultState());
            player.setYaw(axis == Direction.Axis.X ? 0 : 90);
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.DUST_NET.getDefaultStack());
            var hit = new BlockHitResult(Vec3d.ofBottomCenter(mouth), Direction.UP, mouth.down(), false);
            var ctx = new ItemUsageContext(player, Hand.MAIN_HAND, hit);
            c.assertTrue(player.getMainHandStack().useOnBlock(ctx).isAccepted()
                    && w.getBlockState(mouth) == NET.with(HORIZONTAL_AXIS, axis), "Side placement missed " + side);
            c.assertTrue(!Winnower.sift(frame,w,p,player,wind,25,false)
                    && w.getBlockState(p.up()) == READY, "Bare mesh caught fine earth");
            player.setStackInHand(Hand.MAIN_HAND, ItemInit.PLUME_FIBER.getDefaultStack());
            use(w,mouth,player);
            c.assertTrue(Winnower.driftEnd(w,p,wind,25).equals(mouth)
                    && Winnower.sift(frame,w,p,player,wind,25,false)
                    && w.getBlockState(mouth).get(DustNet.DUST) == 1
                    && w.getBlockState(p.up()) == WINNOWED, "Flow skipped the outlet net " + side);
            w.removeBlock(mouth,false);
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void missedCatchStaysInSieve(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 16, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p, FRAME);
        w.setBlockState(p.up(), BlockInit.SIEVE.getDefaultState());
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.ASH, Sieve.BATCH));
        use(w,p.up(),player);
        for (int i = 0; i < 8; i++) stroke(w,p.up(),player);
        use(w,p,player);
        c.assertTrue(w.getBlockState(p.up()) == READY && player.getInventory().isEmpty(),
                "A failed shake discarded the fines or awarded a product");
        use(w,p.up(),player);
        c.assertTrue(w.getBlockState(p.up()) == BlockInit.SIEVE.getDefaultState()
                && player.getInventory().count(ItemInit.PEBBLE) == 1 && player.getInventory().count(Items.SAND) == 0
                && player.getInventory().count(ItemInit.FINE_EARTH) == 0 && player.getInventory().count(ItemInit.ASH) == 0,
                "Lifting a stone bypassed the net");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void diagonalObstructionAndPartialBreak(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(2, 16, 2));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var wind = new AshWind.Weather(Math.atan(.4), .48f, 0);
        var target = p.east(2).south();
        var corner = p.east().south();
        w.setBlockState(p.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(p, FRAME);
        w.setBlockState(p.up(), READY);
        w.setBlockState(target.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(target, LINED);
        w.setBlockState(corner, Blocks.STONE.getDefaultState());
        c.assertTrue(Winnower.downwind(p, wind, 2).equals(target)
                && !Winnower.sift(FRAME, w, p, player, wind, 48, false) && w.getBlockState(p.up()) == READY
                && w.getBlockState(target) == LINED, "Dust passed through a corner");
        w.removeBlock(corner, false);
        c.assertTrue(Winnower.sift(FRAME, w, p, player, wind, 48, false)
                && w.getBlockState(target).get(DustNet.DUST) == 1, "Cannot retry after clearing the chute");
        use(w, p.up(), player);
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.ASH, 7));
        use(w, p.up(), player);
        w.removeBlock(p.down(), false);
        c.assertTrue(w.isAir(p.up()) && nearby(w, p, ItemInit.ASH) == 7
                && nearby(w, p, Items.SAND) == 0 && nearby(w, p, ItemInit.PEBBLE) == 0,
                "A partly filled screen did not return the original amount");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void claySettlesInClearWater(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(2, 2, 2));
        w.setBlockState(p,BlockInit.WOODEN_BARREL_WATER.getDefaultState().with(LeveledBarrel.LEVEL,2));
        var barrel = (WoodenBarrelEntity) w.getBlockEntity(p);
        for (int i = 0; i < 4; i++) barrel.setStack(i, ItemInit.ASH.getDefaultStack());
        for (int i = 0; i < 601; i++) WoodenBarrelEntity.tick(w,p,w.getBlockState(p),barrel);
        c.assertTrue(barrel.getStack(4).isEmpty() && barrel.getStack(0).isOf(ItemInit.ASH), "Ash became clay");
        for (int i = 0; i < 4; i++) barrel.setStack(i, ItemInit.FINE_EARTH.getDefaultStack());
        for (int i = 0; i < 599; i++) WoodenBarrelEntity.tick(w,p,w.getBlockState(p),barrel);
        c.assertTrue(barrel.getStack(4).isEmpty() && barrel.getStack(0).isOf(ItemInit.FINE_EARTH), "Instant clay");
        var saved = barrel.createNbt(w.getRegistryManager());
        barrel.readNbt(saved, w.getRegistryManager());
        WoodenBarrelEntity.tick(w,p,w.getBlockState(p),barrel);
        c.assertTrue(barrel.getStack(4).isOf(Items.CLAY_BALL) && barrel.getStack(4).getCount() == 1
                && w.getBlockState(p).get(LeveledBarrel.LEVEL) == 1, "Clay, save or water cost");
        for (int i = 0; i < 4; i++) c.assertTrue(barrel.getStack(i).isEmpty(), "Unspent earth");
        // Changing to an ordinary recipe cannot reuse a nearly finished settling cycle.
        barrel.setStack(4, ItemStack.EMPTY);
        for (int i = 0; i < 4; i++) barrel.setStack(i, ItemInit.FINE_EARTH.getDefaultStack());
        for (int i = 0; i < 500; i++) WoodenBarrelEntity.tick(w,p,w.getBlockState(p),barrel);
        barrel.setStack(0, ItemInit.PENCIL_PLANT_PLANKS.getDefaultStack());
        for (int i = 1; i < 4; i++) barrel.setStack(i, ItemStack.EMPTY);
        for (int i = 0; i < 39; i++) WoodenBarrelEntity.tick(w,p,w.getBlockState(p),barrel);
        c.assertTrue(barrel.getStack(4).isEmpty(), "Progress leaked into a different recipe");
        WoodenBarrelEntity.tick(w,p,w.getBlockState(p),barrel);
        c.assertTrue(w.getBlockState(p).isOf(BlockInit.WOODEN_BARREL)
                && barrel.getStack(4).isOf(ItemInit.DETOXIFIED_PENCIL_PLANT_PLANKS), "Legacy duration changed");
        c.complete();
    }
}
