package net.thenotfish.alkimicraft.blocks;

import java.util.List;
import net.minecraft.block.Blocks;
import net.minecraft.component.type.PotionContentsComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.item.Items;
import net.minecraft.potion.Potions;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.Properties;
import net.minecraft.test.TestContext;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameMode;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.DewBowl;

import static net.thenotfish.alkimicraft.init.BlockInit.*;

/** Exercise Survival container exchanges and actual channel placement. Each
 * independent layout is one floor above the previous one in the test world. */
public final class IrrigationTrial {
    private final TestContext c;
    private final ServerWorld w;
    private final PlayerEntity player;
    private BlockPos tank;

    private IrrigationTrial(TestContext context) {
        c = context;
        w = c.getWorld();
        player = c.createMockPlayer(GameMode.SURVIVAL);
        tank = c.getAbsolutePos(new BlockPos(2, 2, 2));
    }

    public static void verify(TestContext c) {
        var trial = new IrrigationTrial(c);
        trial.containers();
        trial.budget(4, IRRIGATION_CHANNEL);
        trial.budget(6, STONE_CHANNEL);
        trial.budget(8, TERRACOTTA_CHANNEL);
        // 6 + 4 + 4 + 4 + 3 + 3 = 24. The seventh segment needs another dose.
        trial.budget(6, IRRIGATION_CHANNEL, STONE_CHANNEL, STONE_CHANNEL, STONE_CHANNEL,
                TERRACOTTA_CHANNEL, TERRACOTTA_CHANNEL);
        trial.loop();
        trial.branches();
        c.complete();
    }

    private void start() {
        tank = tank.up(5);
        w.setBlockState(tank.down(), Blocks.STONE.getDefaultState());
        w.setBlockState(tank, WATER_CISTERN.getDefaultState());
        expect(0, false);
    }

    private void expect(int level, boolean open) {
        var state = w.getBlockState(tank);
        c.assertTrue(state.get(WaterCistern.LEVEL) == level && state.get(Properties.OPEN) == open,
                "Expected level " + level + ", open=" + open + " at " + tank + ", got " + state);
    }

    private void use(ItemStack stack) {
        player.setStackInHand(Hand.MAIN_HAND, stack);
        var hit = new BlockHitResult(tank.toCenterPos(), Direction.NORTH, tank, false);
        var state = w.getBlockState(tank);
        if (stack.isEmpty()) c.assertTrue(state.onUse(w, player, hit).isAccepted(), "Gate ignored interaction");
        else c.assertTrue(state.onUseWithItem(stack, w, player, Hand.MAIN_HAND, hit).isAccepted(),
                "Cistern let item use spill through to the world");
    }

    private void exchange(ItemStack input, ItemStack output, int level) {
        use(input.copy());
        c.assertTrue(ItemStack.areEqual(player.getMainHandStack(), output),
                "Exchange " + input + " returned " + player.getMainHandStack() + ", expected " + output);
        expect(level, false);
    }

    private void reject(ItemStack input) {
        exchange(input, input, w.getBlockState(tank).get(WaterCistern.LEVEL));
    }

    private static ItemStack bottle() {
        return PotionContentsComponent.createStack(Items.POTION, Potions.WATER);
    }

    private void containers() {
        start();
        var glass = Items.GLASS_BOTTLE.getDefaultStack();
        var bucket = Items.BUCKET.getDefaultStack();
        var wood = ItemInit.WOODEN_BUCKET.getDefaultStack();
        var water = Items.WATER_BUCKET.getDefaultStack();
        var woodenWater = ItemInit.WATER_WOODEN_BUCKET.getDefaultStack();
        reject(glass);
        reject(bucket);
        reject(ItemInit.TOXIC_SEWAGE_BUCKET.getDefaultStack());
        reject(ItemInit.SEWAGE_WOODEN_BUCKET.getDefaultStack());
        reject(DewBowl.withAmount(glass, DewBowl.CAPACITY));
        reject(PotionContentsComponent.createStack(Items.POTION, Potions.AWKWARD));
        reject(new ItemStack(ItemInit.DEWDROP, 3));
        exchange(bottle(), glass, 1);
        reject(bucket);
        reject(wood);
        exchange(glass, bottle(), 0);
        exchange(water, bucket, 3);
        exchange(woodenWater, wood, 6);
        exchange(new ItemStack(ItemInit.DEWDROP, 5), new ItemStack(ItemInit.DEWDROP), 9);
        exchange(bottle(), glass, 10);
        reject(woodenWater);
        reject(new ItemStack(ItemInit.DEWDROP, 4));
        exchange(bottle(), glass, 11);
        exchange(bottle(), glass, 12);
        reject(bottle());
        reject(water);
        exchange(wood, woodenWater, 9);
        exchange(bucket, water, 6);
        player.setSneaking(true);
        use(ItemStack.EMPTY);
        player.setSneaking(false);
        expect(6, false);
        use(ItemStack.EMPTY);
        expect(6, true);
        tick(tank);
        expect(6, true);
    }

    private void lay(BlockPos pos, IrrigationChannel channel) {
        w.setBlockState(pos.down(), Blocks.STONE.getDefaultState());
        var hit = new BlockHitResult(Vec3d.ofBottomCenter(pos), Direction.UP, pos.down(), false);
        var stack = new ItemStack(channel);
        player.setStackInHand(Hand.MAIN_HAND, stack);
        stack.useOnBlock(new ItemUsageContext(player, Hand.MAIN_HAND, hit));
        c.assertTrue(w.getBlockState(pos).isOf(channel) && stack.isEmpty(), "Cannot lay channel at " + pos);
    }

    private void wet(BlockPos pos, boolean expected) {
        var state = w.getBlockState(pos);
        c.assertTrue(state.getBlock() instanceof IrrigationChannel && IrrigationChannel.isWet(state) == expected
                && state.getFluidState().isEmpty(), "Expected wet=" + expected + " at " + pos + ", got " + state);
    }

    private void tick(BlockPos pos) {
        w.getBlockState(pos).scheduledTick(w, pos, w.random);
    }

    private void budget(int count, IrrigationChannel... materials) {
        start();
        var route = List.of(tank.east(), tank.east(2), tank.east(2).north(), tank.east(2).north(2),
                tank.east().north(2), tank.north(2), tank.west().north(2), tank.west(2).north(2), tank.west(2).north());
        for (int i = 0; i <= count; i++) lay(route.get(i), materials[i % materials.length]);
        exchange(bottle(), Items.GLASS_BOTTLE.getDefaultStack(), 1);
        use(ItemStack.EMPTY);
        c.assertTrue(w.getBlockState(tank).get(WaterCistern.LEVEL) == 0, "Free irrigation");
        for (int i = 0; i <= count; i++) wet(route.get(i), i < count);
    }

    private void loop() {
        start();
        var ring = List.of(tank.east(), tank.east(2), tank.east(2).south(), tank.east().south());
        for (var pos : ring) lay(pos, IRRIGATION_CHANNEL);
        exchange(Items.WATER_BUCKET.getDefaultStack(), Items.BUCKET.getDefaultStack(), 3);
        use(ItemStack.EMPTY);
        for (var pos : ring) wet(pos, true);
        expect(2, true);
        tick(tank);
        expect(2, true);
        var end = ring.get(2);
        tick(end);
        wet(end, false);
        tick(tank);
        wet(end, true);
        expect(1, true);
        use(ItemStack.EMPTY);
        tick(end);
        tick(tank);
        wet(end, false);
        expect(1, false);
        w.removeBlock(tank.east(), false);
        use(ItemStack.EMPTY);
        tick(tank);
        wet(end, false);
        expect(1, true);
    }

    private void branches() {
        start();
        c.assertFalse(STONE_CHANNEL.getDefaultState().canPlaceAt(w, tank.east()), "Floating channel");
        for (var dir : Direction.Type.HORIZONTAL) lay(tank.offset(dir), STONE_CHANNEL);
        var lower = tank.east(2).down();
        var higher = tank.west(2).up();
        lay(lower, STONE_CHANNEL);
        lay(higher, STONE_CHANNEL);
        exchange(Items.WATER_BUCKET.getDefaultStack(), Items.BUCKET.getDefaultStack(), 3);
        use(ItemStack.EMPTY);
        for (var dir : Direction.Type.HORIZONTAL) wet(tank.offset(dir), true);
        wet(lower, true);
        wet(higher, false);
        expect(2, true);
        var outlet = IrrigationChannel.ENDS.get(Direction.EAST);
        c.assertTrue(w.getBlockState(tank.east()).get(outlet) == IrrigationChannel.End.DROP, "Missing drop");
        w.removeBlock(lower.down(), false);
        c.assertTrue(w.isAir(lower) && w.getBlockState(tank.east()).get(outlet) == IrrigationChannel.End.NONE,
                "Unsupported channel or stale drop connection");
    }
}
