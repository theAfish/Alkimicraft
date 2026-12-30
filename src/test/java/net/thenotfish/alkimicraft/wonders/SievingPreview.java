package net.thenotfish.alkimicraft.wonders;

import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.ItemEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.minecraft.world.GameMode;
import net.minecraft.world.Heightmap;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.DustNet;
import net.thenotfish.alkimicraft.blocks.LeveledBarrel;
import net.thenotfish.alkimicraft.blocks.Sieve;
import net.thenotfish.alkimicraft.blocks.Winnower;
import net.thenotfish.alkimicraft.client.gui.FieldGuideTrial;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.preview.HudAccess;
import net.thenotfish.alkimicraft.screen.WoodenBarrelScreenHandler;
import net.thenotfish.alkimicraft.weather.AshWind;
import org.slf4j.LoggerFactory;

import static net.minecraft.state.property.Properties.HORIZONTAL_AXIS;
import static net.thenotfish.alkimicraft.init.BlockInit.*;

/** Disposable The Dry world for the paired screens. No helper commands or preview code ship in the mod. */
final class SievingPreview {
    private static volatile BlockPos target;
    private static int pausedStage;
    static final int FIRST = 156;
    static final int RELEASE = 56;
    static final int BATCH_TICKS = RELEASE + 16;
    static final int FULL = FIRST + 4 * BATCH_TICKS;
    static final int HARVEST = FULL + 12;
    static final int SETTLE = HARVEST + 31;
    static final int END = SETTLE + 651;

    static BlockPos build(ServerPlayerEntity player) {
        var w = player.getServerWorld();
        var p = BranchCamp.build(player).north(8);
        for (int x = -9; x <= 7; x++) for (int z = -6; z <= 4; z++) {
            var ground = p.add(x, 0, z);
            int top = w.getTopY(Heightmap.Type.WORLD_SURFACE,ground.getX(),ground.getZ()) - p.getY();
            for (int y = top; y >= 0; y--) w.removeBlock(ground.up(y), false);
            for (int y = Math.min(-1, top-1); y <= -1; y++) w.setBlockState(ground.up(y), ASH_BLOCK.getDefaultState());
        }
        for (int i = 0; i < 4; i++) {
            var q = p.west(i + 3);
            w.setBlockState(q.down(), BRANCH_DECK.getDefaultState().with(HORIZONTAL_AXIS,Direction.Axis.X));
            w.setBlockState(q,SIEVE.getDefaultState().with(Sieve.STAGE, i == 0 ? 0 : Sieve.BATCH + i - 1));
        }
        w.setBlockState(p, WINNOWER.getDefaultState().with(HORIZONTAL_AXIS,Direction.Axis.X));
        w.setBlockState(p.up(), SIEVE.getDefaultState().with(Sieve.STAGE,Sieve.WINNOWED));
        w.setBlockState(p.east(2), DUST_NET.getDefaultState().with(HORIZONTAL_AXIS,Direction.Axis.X)
                .with(DustNet.LINED,true).with(DustNet.DUST,3));
        w.setBlockState(p.add(-2,0,2), WIND_VANE.getDefaultState());
        w.setBlockState(p.add(2,0,3), WOODEN_BARREL_WATER.getDefaultState().with(LeveledBarrel.LEVEL,3));
        player.getInventory().clear();
        return p;
    }

    static void prepare(ServerPlayerEntity player, BlockPos p) {
        var w = player.getServerWorld();
        // Reset the display sample first so removing it cannot spill rewards into the survival trial.
        w.setBlockState(p.up(), SIEVE.getDefaultState());
        w.removeBlock(p.up(),false);
        w.removeBlock(p.east(2),false);
        w.removeBlock(p,false);
        for (int i = 0; i < 4; i++) {
            var q = p.west(i + 3);
            w.setBlockState(q, SIEVE.getDefaultState());
            w.removeBlock(q, false);
            w.setBlockState(q.down(), ASH_BLOCK.getDefaultState());
        }
        w.setBlockState(p.add(2,0,2), ASH_BLOCK.getDefaultState());
        var wind = AshWind.forecast(w.getTime() + 12);
        var net = p.offset(Winnower.outlet(Winnower.channel(wind), wind));
        player.changeGameMode(GameMode.SURVIVAL);
        var inv = player.getInventory();
        inv.clear();
        inv.setStack(0,ItemInit.SIEVE.getDefaultStack());
        inv.setStack(1,ItemInit.PLUME_FIBER.getDefaultStack());
        inv.setStack(2, digAsh(player, p.east(5).north(3)));
        inv.setStack(3,ItemInit.WINNOWER.getDefaultStack());
        inv.setStack(5,ItemInit.DUST_NET.getDefaultStack());
        inv.selectedSlot = 0;
        player.playerScreenHandler.sendContentUpdates();
        target = net;
        LoggerFactory.getLogger("SievingPreview").info("Wind at {} heading={} speed={} target={}", p,
                wind.bearing(), Winnower.windPercent(w,p,wind), net);
    }

    /** Compare grain, timber and net colours in daylight after verifying the survival inventory. */
    static void display(ServerPlayerEntity player, BlockPos p) {
        var w = player.getServerWorld();
        player.changeGameMode(GameMode.CREATIVE);
        player.getAbilities().flying = true;
        player.sendAbilitiesUpdate();
        w.removeBlock(p.add(2,0,2), false);
        w.setBlockState(p.up(), SIEVE.getDefaultState().with(Sieve.STAGE, Sieve.WINNOWED));
        w.setBlockState(target, w.getBlockState(target).with(DustNet.DUST, 2));
        var net = DUST_NET.getDefaultState().with(HORIZONTAL_AXIS, Direction.Axis.Z);
        w.setBlockState(p.add(-2,0,-5), net);
        for (int i = 0; i <= DustNet.CAPACITY; i++)
            w.setBlockState(p.add(i - 1,0,-5), net.with(DustNet.LINED, true).with(DustNet.DUST, i));
        w.setBlockState(p.add(6,0,-1), WOODEN_BARREL.getDefaultState());
        for (int i = 1; i <= 3; i++) {
            w.setBlockState(p.add(6,0,-1-i), WOODEN_BARREL_WATER.getDefaultState().with(LeveledBarrel.LEVEL,i));
            w.setBlockState(p.add(6,0,-1+i), WOODEN_BARREL_SEWAGE.getDefaultState().with(LeveledBarrel.LEVEL,i));
        }
    }

    /** Exercise real survival break callbacks as well as loot tables in the disposable test world. */
    private static ItemStack digAsh(ServerPlayerEntity player, BlockPos bank) {
        var world = player.getServerWorld();
        if (!world.isAir(bank)) throw new AssertionError("Occupied sample site");
        int count = 0, blocks = 0, seeds = 0;
        var sample = ItemStack.EMPTY;
        int needed = 4 * Sieve.BATCH;
        while (count < needed && blocks < needed) {
            world.setBlockState(bank, ASH_BLOCK.getDefaultState());
            if (!player.interactionManager.tryBreakBlock(bank)) throw new AssertionError("Cannot dig ash");
            int before = count;
            for (var drop : world.getEntitiesByClass(ItemEntity.class, new Box(bank), e -> e.isAlive())) {
                var stack = drop.getStack();
                if (stack.isOf(ItemInit.ASH)) {
                    count += stack.getCount();
                    if (sample.isEmpty()) sample = stack.copy();
                    else sample.increment(Math.min(stack.getCount(), needed - sample.getCount()));
                } else if (stack.isOf(AshWonders.ORGAN_SEED) || stack.isOf(AshWonders.TREE_SEED)) seeds++;
                else if (!stack.isOf(ItemInit.PEBBLE) && !stack.isOf(Items.STICK))
                    throw new AssertionError("Unexpected ash drop " + stack);
                // Keep only the ash. Loose pebbles would interfere with the yield check.
                drop.discard();
            }
            if (count - before < 1 || count - before > 3) throw new AssertionError("Bad ash yield " + (count - before));
            blocks++;
        }
        LoggerFactory.getLogger("SievingPreview").info("Dug {} blocks, got {} ash and {} seeds", blocks, count, seeds);
        if (sample.getCount() != needed) throw new AssertionError("Not enough ash");
        return sample;
    }

    private static void aim(MinecraftClient c, Vec3d goal) {
        var d = goal.subtract(c.player.getEyePos());
        c.player.setYaw((float) Math.toDegrees(Math.atan2(-d.x,d.z)));
        c.player.setPitch((float) Math.toDegrees(Math.atan2(-d.y,d.horizontalLength())));
    }

    private static void use(MinecraftClient c, BlockPos pos, double y, int slot) {
        c.player.getInventory().selectedSlot = slot;
        var v = Vec3d.ofBottomCenter(pos).add(0,y,0);
        aim(c,v);
        var result = c.interactionManager.interactBlock(c.player,Hand.MAIN_HAND,new BlockHitResult(v,Direction.UP,pos,false));
        if (!result.isAccepted()) throw new AssertionError("Use failed at " + pos + " with " + c.player.getMainHandStack());
    }

    /** Drive the normal use key so vanilla repeats, release and the last empty stack all get exercised. */
    private static void sift(MinecraftClient c, BlockPos tray, int elapsed) {
        int batch = elapsed / BATCH_TICKS + 1;
        int phase = elapsed % BATCH_TICKS;
        var inv = c.player.getInventory();
        var key = c.options.useKey;
        int stage = c.world.getBlockState(tray).get(Sieve.STAGE);
        if (inv.selectedSlot != 2 || !c.options.hudHidden)
            throw new AssertionError("Lost the ash slot or hidden HUD during batch " + batch);
        if (phase == 0) {
            if (!(c.crosshairTarget instanceof BlockHitResult hit) || !hit.getBlockPos().equals(tray)
                    || hit.getSide() != Direction.UP || stage != 0)
                throw new AssertionError("Missed the empty screen " + c.crosshairTarget + " stage=" + stage);
            key.setPressed(true);
        }
        if (batch <= 2) {
            // Pause once by releasing, once by looking away without releasing.
            if (batch == 1 && phase == 13) key.setPressed(false);
            if (batch == 2 && phase >= 13 && phase < 24) aim(c, Vec3d.ofCenter(tray.west(3)));
            if (phase == 18) pausedStage = stage;
            if (phase == 24) {
                if (stage != pausedStage || stage == Sieve.BATCH || !Sieve.canSift(stage))
                    throw new AssertionError("Interrupted batch did not pause mid-sift " + pausedStage + " -> " + stage);
                if (batch == 1) key.setPressed(true);
            }
        }
        if (phase == RELEASE) {
            key.setPressed(false);
            var net = c.world.getBlockState(target);
            var hand = c.player.getMainHandStack();
            if (stage != Sieve.WINNOWED || !net.get(DustNet.LINED) || net.get(DustNet.DUST) != batch
                    || inv.count(ItemInit.PEBBLE) != batch - 1 || hand.getCount() != (4 - batch) * Sieve.BATCH
                    || (!hand.isEmpty() && !hand.isOf(ItemInit.ASH)))
                throw new AssertionError("Held batch " + batch + " stage=" + stage + " net=" + net + " hand=" + hand
                        + " wind=" + AshWind.forecast(c.world.getTime()));
        }
        // Keep the pickup press down past a vanilla repeat. It must not load the next batch.
        if (phase == RELEASE + 4) key.setPressed(true);
        if (phase == RELEASE + 12) key.setPressed(false);
        if (phase == BATCH_TICKS - 1 && (stage != 0 || inv.count(ItemInit.PEBBLE) != batch
                || inv.count(ItemInit.ASH) != (4 - batch) * Sieve.BATCH))
            throw new AssertionError("Pickup changed the next batch " + batch + " stage=" + stage + " " + inv.main);
    }

    static void test(MinecraftClient c, BlockPos p, int tick) {
        var w = c.world;
        var hud = (HudAccess) c.inGameHud;
        if (hud.getOverlayRemaining() > 0)
            throw new AssertionError("Unexpected action bar message " + hud.getOverlayMessage());
        // Place each piece through the actual client, standing beside the airflow.
        if (tick == 122) use(c,p.down(),1,3);
        if (tick == 130) {
            var frame = w.getBlockState(p);
            var wind = AshWind.forecast(w.getTime());
            if (!frame.isOf(WINNOWER) || !p.offset(Winnower.outlet(frame.get(HORIZONTAL_AXIS),wind)).equals(target))
                throw new AssertionError("Stand failed to face the draft " + frame + " wind=" + wind);
            use(c,p,1,0);
        }
        if (tick == 138) use(c,target.down(),1,5);
        if (tick == 146) {
            var net = w.getBlockState(target);
            if (!net.isOf(DUST_NET) || net.get(HORIZONTAL_AXIS) != w.getBlockState(p).get(HORIZONTAL_AXIS))
                throw new AssertionError("Panel tangent to the outlet " + net);
            if (net.get(DustNet.DUST) > 0) use(c,target,.5,4);
        }
        if (tick == 149) use(c,target,.5,1);
        if (tick == FIRST - 4) c.player.getInventory().selectedSlot = 2;
        if (tick >= FIRST - 4 && tick < FULL) {
            aim(c, Vec3d.ofBottomCenter(p.up()).add(0, .5, 0));
            if (tick >= FIRST) sift(c, p.up(), tick - FIRST);
        } else if (tick >= 122 && tick <= HARVEST + 12) {
            aim(c,Vec3d.ofBottomCenter(p).lerp(Vec3d.ofBottomCenter(target),.48).add(0,.76,0));
        }
        if (tick == FIRST + BATCH_TICKS) {
            var recipes = c.player.getRecipeBook();
            if (!recipes.contains(AlkimiCraft.id("sieve")) || !recipes.contains(AlkimiCraft.id("winnower")))
                throw new AssertionError("Silent recipes are missing from the recipe book");
        }
        if (tick == HARVEST) {
            if (w.getBlockState(target).get(DustNet.DUST) != DustNet.CAPACITY)
                throw new AssertionError("Net did not fill after four batches");
            use(c,target,.5,4);
        }
        if (tick == HARVEST + 13) c.options.hudHidden = false;
        var barrel = p.add(2,0,3);
        if (tick == HARVEST + 18) {
            var inv = c.player.getInventory();
            if (inv.count(ItemInit.ASH) != 0 || inv.count(ItemInit.PLANT_ASH) != 0
                    || inv.count(ItemInit.PEBBLE) != 4 || inv.count(Items.SAND) != 0 || inv.count(ItemInit.FINE_EARTH) != 4
                    || inv.count(Items.CLAY_BALL) != 0 || w.getBlockState(target).get(DustNet.DUST) != 0)
                throw new AssertionError("Unexpected survival inventory " + inv.main);
            use(c,barrel,.95,4);
        }
        if (tick == SETTLE) {
            var menu = (WoodenBarrelScreenHandler) c.player.currentScreenHandler;
            var source = menu.slots.stream().filter(s -> s.getStack().isOf(ItemInit.FINE_EARTH)).findFirst().orElseThrow();
            c.interactionManager.clickSlot(menu.syncId,source.id,0,SlotActionType.PICKUP,c.player);
            for (int i = 0; i < 4; i++) c.interactionManager.clickSlot(menu.syncId,i,1,SlotActionType.PICKUP,c.player);
        }
        if (tick == SETTLE + 295) {
            var menu = (WoodenBarrelScreenHandler) c.player.currentScreenHandler;
            if (menu.getMixProgress() < 1 || menu.getMixProgress() > 22 || menu.getSlot(4).hasStack())
                throw new AssertionError("Incorrect settling time or stalled barrel");
            FieldGuideTrial.validate(c);
        }
        if (tick == SETTLE + 630) {
            var menu = c.player.currentScreenHandler;
            if (!menu.getSlot(4).getStack().isOf(Items.CLAY_BALL) || w.getBlockState(barrel).get(LeveledBarrel.LEVEL) != 2)
                throw new AssertionError("Missing clay or incorrect water level");
            c.interactionManager.clickSlot(menu.syncId,4,0,SlotActionType.QUICK_MOVE,c.player);
            c.player.closeHandledScreen();
        }
        if (tick == END) {
            var inv = c.player.getInventory();
            if (inv.count(Items.CLAY_BALL) != 1 || inv.count(ItemInit.FINE_EARTH) != 0
                    || inv.count(ItemInit.PEBBLE) != 4 || inv.count(Items.SAND) != 0)
                throw new AssertionError("Incorrect payout " + inv.main);
            LoggerFactory.getLogger("SievingPreview").info("64 ash, 4 batches, 4 pebbles, 0 sand, 4 fine earth, 1 water level, 1 clay ball");
        }
    }
}
