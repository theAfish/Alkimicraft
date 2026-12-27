package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.item.ItemStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.GameRules;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.world.LoadedChunks;
import static net.minecraft.state.property.Properties.AGE_3;
import static net.thenotfish.alkimicraft.weather.SurfaceClimate.nightCooling;

/** The legacy beads property records moisture in the standing fibers. */
public final class PlumeDew extends AshPioneer {
    public static final IntProperty BEADS = IntProperty.of("beads", 0, 6);
    public static final IntProperty DROUGHT = IntProperty.of("drought", 0, 6);

    private static final float MIN_MIST = .068f;

    public PlumeDew() {
        super(Kind.PLUMEGRASS);
        setDefaultState(getDefaultState().with(BEADS, 0).with(DROUGHT, 0).with(BrushBarrier.GRID, false));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(BEADS, BrushBarrier.GRID);
    }

    private static boolean clustered(ServerWorld world, BlockPos pos) {
        boolean loaded = LoadedChunks.covers(world, pos, 2);
        int stems = 0;
        for (var p : BlockPos.iterate(pos.add(-2, -1, -2), pos.add(2, 1, 2))) {
            if (!loaded && !LoadedChunks.contains(world, p)) continue;
            var state = world.getBlockState(p);
            if (state.isOf(BlockInit.PLUMEGRASS) && state.get(AGE_3) >= 2 && DryClimate.exposed(world, p)
                    && ++stems >= 4) return true;
        }
        return false;
    }

    private static String need(ServerWorld world, BlockPos pos, DryClimate.Report air) {
        if (!world.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE)) return "paused";
        if (!DryClimate.exposed(world, pos)) return "roof";
        if (!clustered(world, pos)) return "cluster";
        if (air.humidity() < MIN_MIST) return "dry";
        if (air.temperature() > 40) return "hot";
        if (nightCooling(world.getTimeOfDay()) == 0) return "daylight";
        return "forming";
    }

    @Override protected IntProperty healthProperty() { return DROUGHT; }

    public static void observe(ServerWorld world, BlockPos pos, DryClimate.Report air, long day) {
        var state = world.getBlockState(pos);
        if (!state.isOf(BlockInit.PLUMEGRASS) || state.get(DROUGHT) > 0) return;
        int n = state.get(BEADS);
        if (state.get(AGE_3) != 3 || n == 6) return;
        float chance = condensationChance(air, day);
        if (chance > 0 && world.random.nextFloat() < chance && DryClimate.exposed(world, pos) && clustered(world, pos)) {
            world.setBlockState(pos, state.with(BEADS, n + 1), Block.NOTIFY_LISTENERS);
        } else if (n > 0 && (air.humidity() < MIN_MIST || air.temperature() > 40) && world.random.nextFloat() < .012f) {
            world.setBlockState(pos, state.with(BEADS, n - 1), Block.NOTIFY_LISTENERS);
        }
    }

    // Chance of catching one sixth of a drop per five-second local climate sample.
    public static float condensationChance(DryClimate.Report air, long day) {
        if (air.humidity() < MIN_MIST || air.temperature() > 40) return 0;
        float moisture = Math.clamp((air.humidity() - MIN_MIST) / .12f, 0f, 1f);
        float cooling = Math.clamp((40 - air.temperature()) / 12f, 0f, 1f);
        return nightCooling(day) * (.087f + .11f * moisture) * (.65f + .35f * cooling);
    }

    @Override protected void inspect(ServerWorld world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY && state.get(DROUGHT) > 0) {
            player.sendMessage(Text.translatable("soot.wilting"), true);
            return;
        }
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || state.get(AGE_3) < 3) {
            super.inspect(world, pos, state, player);
            return;
        }
        var air = DryClimate.get(world).report(world, pos);
        String status = state.get(BEADS) == 6 ? "ready" : need(world, pos, air);
        player.sendMessage(Text.translatable("soot." + status, state.get(BEADS),
                Math.round(air.humidity() * 100), Math.round(air.temperature())), true);
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                                      PlayerEntity player, Hand hand, BlockHitResult hit) {
        if (hand == Hand.MAIN_HAND && stack.isOf(Items.SHEARS) && PlumeHarvest.canGather(player, state))
            return ItemActionResult.CONSUME;
        return super.onUseWithItem(stack, state, world, pos, player, hand, hit);
    }

    // The cutter and a hand harvest both remove just the head, including its stored moisture.
    boolean cut(ServerWorld server, BlockPos pos, BlockState state, PlayerEntity player) {
        if (state.get(AGE_3) != 3 || server.getBlockState(pos) != state
                || !server.setBlockState(pos, state.with(BEADS, 0).with(AGE_3, 2))) return false;
        server.scheduleBlockTick(pos, this, delay(server, pos) * 20);
        var fiber = state.get(BEADS) == 6 ? ItemInit.WET_PLUME_FIBER : ItemInit.PLUME_FIBER;
        player.getInventory().offerOrDrop(fiber.getDefaultStack());
        server.spawnParticles(new net.minecraft.particle.ItemStackParticleEffect(
                net.minecraft.particle.ParticleTypes.ITEM, fiber.getDefaultStack()),
                pos.getX() + .5, pos.getY() + .8, pos.getZ() + .5, 4, .14, .12, .14, .025);
        return true;
    }

    void harvest(ServerWorld server, BlockPos pos, BlockState state, PlayerEntity player) {
        if (!cut(server, pos, state, player)) return;
        var tool = player.getMainHandStack();
        boolean sheared = tool.isOf(Items.SHEARS);
        // Shears recover extra dry stalk fiber without duplicating the stored water.
        if (sheared) {
            tool.damage(1, player, LivingEntity.getSlotForHand(Hand.MAIN_HAND));
            player.getInventory().offerOrDrop(ItemInit.PLUME_FIBER.getDefaultStack());
        }
        player.swingHand(Hand.MAIN_HAND, true);
        server.playSound(null, pos, sheared ? SoundEvents.ENTITY_SHEEP_SHEAR : SoundEvents.BLOCK_GRASS_BREAK,
                SoundCategory.BLOCKS, .8f, 1f);
    }
}
