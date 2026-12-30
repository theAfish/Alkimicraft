package net.thenotfish.alkimicraft.glass;

import java.util.Arrays;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.block.*;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.recipe.RecipeType;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.GameTest;
import net.minecraft.test.TestContext;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.wonders.AshWonders;

import static net.minecraft.state.property.Properties.HORIZONTAL_FACING;
import static net.thenotfish.alkimicraft.glass.GlassKiln.STAGE;
import static net.thenotfish.alkimicraft.glass.Glassworks.*;

public final class GlassTrial implements FabricGameTest {
    private static void recipe(TestContext c, Item out, Item... in) {
        var w = c.getWorld();
        var grid = CraftingRecipeInput.create(2, 2, Arrays.stream(in).map(Item::getDefaultStack).toList());
        var matches = w.getRecipeManager().getAllMatches(RecipeType.CRAFTING, grid, w);
        c.assertTrue(matches.size() == 1 && matches.getFirst().value().craft(grid, w.getRegistryManager()).isOf(out),
                "Ambiguous or missing recipe " + out);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void glassMaterials(TestContext c) {
        var w = c.getWorld();
        var bricks = KILN_BRICKS.asItem();
        recipe(c, bricks, Items.BRICK, Items.CLAY_BALL, ItemInit.ASH, Items.SAND);
        recipe(c, GLASS_KILN.asItem(), bricks, bricks, Items.CLAY_BALL, Items.CLAY_BALL);
        recipe(c, KILN_CROWN.asItem(), bricks, bricks, Items.BRICK, Items.AIR);
        recipe(c, ANNEALING_CHAMBER.asItem(), bricks, bricks, ItemInit.ASH, ItemInit.PEBBLE);
        recipe(c, UNFIRED_BLOWPIPE, Items.CLAY_BALL, ItemInit.REED, Items.SAND, Items.AIR);
        recipe(c, GLASS_BATCH, Items.SAND, Items.SAND, SODA_ASH, ItemInit.CALCAREOUS_SANDSTONE);
        recipe(c, GLASS_BATCH, Items.SAND, Items.SAND, POTASH, ItemInit.CALCAREOUS_SANDSTONE);
        recipe(c, SAND_BATH.asItem(), bricks, Items.BRICK, Items.SAND, Items.SAND);
        recipe(c, EVAPORATING_DISH.asItem(), Items.BRICK, Items.BRICK, Items.CLAY_BALL, Items.AIR);
        recipe(c, GLASS_BATCH, Items.SAND, ItemInit.PLANT_ASH, ItemInit.PLANT_ASH, ItemInit.CALCAREOUS_SANDSTONE);
        recipe(c, GLASS_BATCH, Items.SAND, Items.SAND, ItemInit.PLANT_ASH, ItemInit.PLANT_ASH);
        recipe(c, GLASS_BATCH, Items.SAND, Items.SAND, ItemInit.PLANT_ASH, SODA_ASH);
        recipe(c, GLASS_BATCH, Items.SAND, Items.SAND, ItemInit.PLANT_ASH, POTASH);
        var p = c.getAbsolutePos(new BlockPos(3, 4, 3));
        for (int age : new int[]{0,3}) {
            var plant = BlockInit.GLASSWORT.getDefaultState().with(Properties.AGE_3, age);
            var drops = Block.getDroppedStacks(plant, w, p, null);
            c.assertTrue(drops.stream().filter(s -> s.isOf(GLASSWORT_SPRIG)).count() == (age == 3 ? 1 : 0), "Sprig yield");
        }
        for (var input : new Item[]{Items.CLAY_BALL, GLASSWORT_SPRIG}) {
            var inv = new SingleStackRecipeInput(input.getDefaultStack());
            var result = w.getRecipeManager().getFirstMatch(RecipeType.CAMPFIRE_COOKING, inv, w).orElseThrow()
                    .value().craft(inv, w.getRegistryManager());
            c.assertTrue(result.isOf(input == Items.CLAY_BALL ? Items.BRICK : SODA_ASH), "Tipi precursor");
        }
        c.complete();
    }

    private static void use(ServerWorld w, BlockPos p, PlayerEntity player, ItemStack stack) {
        player.setStackInHand(Hand.MAIN_HAND, stack);
        var hit = new BlockHitResult(p.toCenterPos(), Direction.NORTH, p, false);
        var state = w.getBlockState(p);
        if (stack.isEmpty()) state.onUse(w, player, hit);
        else state.onUseWithItem(stack, w, player, Hand.MAIN_HAND, hit);
    }

    private static BlockPos build(TestContext c, Direction facing, boolean vaulted) {
        var w = c.getWorld();
        var centre = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var p = centre.offset(facing);
        var brick = KILN_BRICKS.getDefaultState();
        for (int x=-1; x<=1; x++) for (int z=-1; z<=1; z++) {
            var pos = centre.add(x,0,z);
            w.setBlockState(pos.down(), Blocks.COBBLESTONE.getDefaultState());
            if (x != 0 || z != 0) w.setBlockState(pos, brick);
            if (vaulted && Math.abs(x)+Math.abs(z)==1) w.setBlockState(pos.up(), brick);
        }
        w.setBlockState(p, GLASS_KILN.getDefaultState().with(HORIZONTAL_FACING, facing));
        w.setBlockState(p.offset(facing.rotateYClockwise()),
                ANNEALING_CHAMBER.getDefaultState().with(HORIZONTAL_FACING, facing));
        if (vaulted) w.setBlockState(centre.up(), KILN_CROWN.getDefaultState());
        c.assertTrue(KilnStructure.inspect(w,p,facing) == (vaulted ? KilnStructure.Form.VAULTED : KilnStructure.Form.OPEN),
                "Orientation " + facing);
        return p;
    }

    private static void tick(ServerWorld w, BlockPos p, int n) {
        for (int i=0; i<n; ++i) w.getBlockState(p).scheduledTick(w, p, w.random);
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void roofAndDraught(TestContext c) {
        var w = c.getWorld();
        for (var facing : Direction.Type.HORIZONTAL) {
            var p = build(c, facing, true);
            var centre = p.offset(facing.getOpposite());
            c.assertTrue(w.getBlockState(p.up()).getOutlineShape(w,p.up()).getMax(Direction.Axis.Y) == .5, "Vault height");
            w.setBlockState(centre.up(2), Blocks.STONE.getDefaultState());
            c.assertTrue(KilnStructure.inspect(w,p,facing) == KilnStructure.Form.BLOCKED, "Capped chimney");
            w.removeBlock(centre.up(2),false);
            w.removeBlock(centre.up(),false);
            c.assertTrue(w.getBlockState(p.up()).getOutlineShape(w,p.up()).getMax(Direction.Axis.Y) == 1, "Restore brick");
            w.removeBlock(centre.down(),false);
            c.assertTrue(KilnStructure.inspect(w,p,facing) == KilnStructure.Form.MISSING_BASE, "Floating kiln");
            for (int x : new int[]{-1,1}) for (int z : new int[]{-1,1})
                w.setBlockState(centre.add(x,-1,z), AshWonders.BOUND.getDefaultState());
            c.assertTrue(KilnStructure.insulated(w,centre), "Bound ash corner pads");
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void lowHearth(TestContext c) {
        var w = c.getWorld();
        var p = build(c, Direction.SOUTH, false);
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        use(w,p,player,Items.OAK_PLANKS.getDefaultStack());
        use(w,p,player,ItemInit.FIRE_PLOUGH.getDefaultStack());
        use(w,p,player,UNFIRED_BLOWPIPE.getDefaultStack());
        tick(w,p,41);
        use(w,p,player,ItemStack.EMPTY);
        c.assertTrue(player.getInventory().count(CLAY_BLOWPIPE) == 1, "Clay pipe");
        player.getInventory().selectedSlot = 2;
        use(w,p,player,Items.IRON_INGOT.getDefaultStack());
        tick(w,p,5);
        use(w,p,player,ItemStack.EMPTY);
        c.assertTrue(player.getInventory().count(HOT_IRON) == 1, "Billet");
        player.getInventory().selectedSlot = 3;
        use(w,p,player,Items.OAK_LOG.getDefaultStack());
        tick(w,p,14);
        use(w,p,player,ItemStack.EMPTY);
        c.assertTrue(player.getInventory().count(Items.CHARCOAL) == 1, "Charcoal");
        player.getInventory().selectedSlot = 4;
        use(w,p,player,GLASS_BATCH.getDefaultStack());
        tick(w,p,18);
        c.assertTrue(w.getBlockState(p).get(STAGE) != 4, "Open kiln melted glass");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void hotShop(TestContext c) {
        var w = c.getWorld();
        var p = build(c, Direction.NORTH, true);
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var fire = (KilnEntity) w.getBlockEntity(p);
        var coal = new ItemStack(Items.CHARCOAL,2);
        use(w,p,player,coal);
        use(w,p,player,ItemInit.FIRE_PLOUGH.getDefaultStack());
        c.assertTrue(coal.getCount() == 1 && player.getMainHandStack().isEmpty(), "Fuel or ignition cost");
        for (var tool : new Item[]{CLAY_BLOWPIPE, IRON_BLOWPIPE}) {
            var batch = GLASS_BATCH.getDefaultStack();
            use(w,p,player,batch);
            c.assertTrue(batch.isEmpty(), "Free glass");
            tick(w,p,7);
            var save = fire.createNbt(w.getRegistryManager());
            fire.readNbt(save,w.getRegistryManager());
            tick(w,p,55);
            c.assertTrue(w.getBlockState(p).get(STAGE) == 4, "Not molten after reload");
            var pipe = tool.getDefaultStack();
            w.setBlockState(p.south(),Blocks.DIRT.getDefaultState());
            use(w,p,player,pipe);
            c.assertTrue(Blowpipe.stage(pipe) == 0, "Blocked hearth");
            w.removeBlock(p.south(), false);
            use(w,p,player,pipe);
            c.assertTrue(Blowpipe.stage(pipe) == 1 && w.getBlockState(p).get(STAGE) == 3, "Gather");
            var spare = tool.getDefaultStack();
            use(w,p,player,spare);
            c.assertTrue(Blowpipe.stage(spare) == 0, "Second gather from one charge");
            player.setStackInHand(Hand.MAIN_HAND,pipe);
            tool.use(w, player, Hand.MAIN_HAND);
            c.assertTrue(Blowpipe.stage(pipe) == 2, "Bubble");
            NbtComponent.set(DataComponentTypes.CUSTOM_DATA,pipe,n -> n.putLong("HotUntil", 0));
            tool.use(w, player, Hand.MAIN_HAND);
            c.assertTrue(Blowpipe.stage(pipe) == 2, "Shaped a cold gather");
            use(w,p,player,pipe);
            tool.use(w, player, Hand.MAIN_HAND);
            c.assertTrue(Blowpipe.stage(pipe) == 3, "Reheat");
            use(w,p.east(),player,pipe);
            c.assertTrue(Blowpipe.stage(pipe) == 0 && pipe.getDamage() == 1, "Detach and wear");
            player.getInventory().selectedSlot = 7;
            use(w,p.east(),player,ItemStack.EMPTY);
            c.assertTrue(w.getBlockState(p.east()).get(STAGE) % 2 == 1, "Removed too soon");
            tick(w,p.east(),1);
            use(w,p.east(),player,ItemStack.EMPTY);
            c.assertTrue(player.getInventory().count(tool == CLAY_BLOWPIPE ? Items.GLASS_BOTTLE : ROUND_FLASK.asItem()) == 1,
                    "Wrong product");
            player.getInventory().selectedSlot = 6;
        }
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void smallBottlesOnShelf(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        w.setBlockState(p.down(), BlockInit.BRANCH_DECK.getDefaultState());
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var hand = Hand.MAIN_HAND;
        player.setStackInHand(hand, new ItemStack(Items.GLASS_BOTTLE, 5));
        var se = new BlockHitResult(p.toCenterPos().add(.25,-.5,.25), Direction.UP, p.down(), false);
        var nw = new BlockHitResult(p.toCenterPos().add(-.25,-.5,-.25), Direction.UP, p.down(), false);
        var bottle = new BlockHitResult(p.toCenterPos().add(.25,0,.25), Direction.UP, p, false);
        c.assertTrue(SmallBottles.place(player,w,hand,se) == ActionResult.PASS && w.isAir(p),
                "Ordinary bottle use must pass through");
        player.setSneaking(true);
        SmallBottles.place(player,w,hand,se);
        c.assertTrue(w.getBlockState(p).isOf(SMALL_BOTTLES) && w.getBlockState(p).get(SmallBottles.SLOTS) == 8,
                "First bottle belongs in the clicked corner");
        player.setSneaking(false);
        SmallBottles.place(player,w,hand,nw);
        c.assertTrue(w.getBlockState(p).get(SmallBottles.SLOTS) == 9, "Second bottle on the empty corner");
        for (int i=0; i<3; i++) SmallBottles.place(player,w,hand,bottle);
        c.assertTrue(w.getBlockState(p).get(SmallBottles.SLOTS) == 15 && player.getMainHandStack().getCount() == 1
                && w.isAir(p.up()), "At most four bottles on one shelf");
        player.getInventory().selectedSlot = 1;
        w.getBlockState(p).onUse(w,player,bottle);
        var remaining = w.getBlockState(p);
        c.assertTrue(remaining.get(SmallBottles.SLOTS) == 7 && player.getInventory().count(Items.GLASS_BOTTLE) == 2,
                "Only the clicked bottle should return to inventory");
        var drops = Block.getDroppedStacks(remaining, w, p, null);
        c.assertTrue(drops.stream().filter(s -> s.isOf(Items.GLASS_BOTTLE)).mapToInt(ItemStack::getCount).sum() == 3,
                "Drop one bottle per occupied corner");
        w.removeBlock(p.down(),false);
        c.assertTrue(w.isAir(p), "Bottles left floating after removing the shelf");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void distillation(TestContext c) {
        var w = c.getWorld();
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        var p = build(c,Direction.WEST,false);
        use(w,p,player,Items.CHARCOAL.getDefaultStack());
        use(w,p,player,ItemInit.FIRE_PLOUGH.getDefaultStack());
        use(w,p,player,ROUND_FLASK.asItem().getDefaultStack());
        tick(w,p,60);
        use(w,p,player,ItemStack.EMPTY);
        c.assertTrue(player.getInventory().count(RETORT.asItem()) == 1,"Reform neck");
        var bath = p.up(2);
        var neck = bath.up();
        var receiver = bath.east();
        w.setBlockState(bath,SAND_BATH.getDefaultState());
        w.setBlockState(receiver.down(),Blocks.STONE.getDefaultState());
        w.setBlockState(neck,RETORT.getDefaultState().with(HORIZONTAL_FACING,Direction.NORTH));
        player.getInventory().selectedSlot = 5;
        use(w,neck,player,ItemStack.EMPTY);
        c.assertTrue(w.getBlockState(neck).get(HORIZONTAL_FACING)==Direction.EAST, "Rotate spout");
        var full = net.thenotfish.alkimicraft.items.DewBowl.withAmount(new ItemStack(Items.BOWL),16);
        use(w,neck,player,full);
        c.assertTrue(player.getMainHandStack().isOf(Items.BOWL), "Lost bowl");
        use(w,bath,player,Items.CHARCOAL.getDefaultStack());
        tick(w,neck,24);
        c.assertTrue(w.isAir(receiver), "No receiver");
        w.setBlockState(receiver,ROUND_FLASK.getDefaultState().with(Properties.HORIZONTAL_AXIS,Direction.Axis.Z));
        tick(w,neck,10);
        w.setBlockState(receiver.up(),Blocks.STONE.getDefaultState());
        tick(w,neck,12);
        c.assertTrue(w.getBlockState(receiver).isOf(ROUND_FLASK),"Distilled through a wall");
        w.removeBlock(receiver.up(),false);
        tick(w,bath,1);
        tick(w,neck,16);
        c.assertTrue(w.getBlockState(receiver).isOf(ROUND_FLASK),"Distilled without heat");
        use(w,bath,player,Items.CHARCOAL.getDefaultStack());
        tick(w,neck,10);
        c.assertTrue(w.getBlockState(receiver).isOf(DISTILLED_FLASK)
                && w.getBlockState(receiver).get(Properties.HORIZONTAL_AXIS)==Direction.Axis.Z,"Receiver");
        use(w,receiver,player,Items.GLASS_BOTTLE.getDefaultStack());
        var bottle = player.getMainHandStack();
        c.assertTrue(bottle.isOf(Items.POTION) && w.getBlockState(receiver).isOf(ROUND_FLASK), "Collect water");
        tick(w,neck,30);
        c.assertTrue(w.getBlockState(receiver).isOf(ROUND_FLASK), "Duplicate water");
        w.setBlockState(neck,EVAPORATING_DISH.getDefaultState());
        use(w,neck,player,ItemInit.PLANT_ASH.getDefaultStack());
        use(w,neck,player,bottle);
        c.assertTrue(player.getMainHandStack().isOf(Items.GLASS_BOTTLE),"Lost bottle");
        tick(w,neck,12);
        player.getInventory().selectedSlot = 6;
        use(w,neck,player,ItemStack.EMPTY);
        c.assertTrue(player.getInventory().count(POTASH)==1,"Potash");
        c.complete();
    }

    @GameTest(templateName = EMPTY_STRUCTURE)
    public void catchLight(TestContext c) {
        var w = c.getWorld();
        var p = c.getAbsolutePos(new BlockPos(3, 3, 3));
        var player = c.createMockPlayer(GameMode.SURVIVAL);
        w.setBlockState(p.down(), BlockInit.BRANCH_DECK.getDefaultState());
        w.setBlockState(p.east().down(), Blocks.DIRT.getDefaultState());
        w.setBlockState(p, ROUND_FLASK.getDefaultState());
        var drop = ItemInit.DEWDROP.getDefaultStack();
        use(w,p,player,drop);
        tick(w,p,1);
        c.assertTrue(drop.isEmpty() && w.getBlockState(p).isOf(DEW_FLASK), "Filling the flask");
        w.setBlockState(p.east(), BlockInit.SNOW_LANTERN_PLANT.getDefaultState().with(Properties.LIT, true));
        tick(w,p,1);
        c.assertTrue(w.getBlockState(p).isOf(GLOW_FLASK), "Capture");
        player.setSneaking(true);
        use(w,p,player,ItemStack.EMPTY);
        c.assertTrue(w.getBlockState(p).isOf(ROUND_FLASK) && player.hasStatusEffect(StatusEffects.NIGHT_VISION), "Release");
        c.complete();
    }
}
