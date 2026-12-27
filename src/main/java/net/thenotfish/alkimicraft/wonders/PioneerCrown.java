package net.thenotfish.alkimicraft.wonders;

import net.minecraft.block.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.*;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;
import static net.minecraft.state.property.Properties.AGE_3;
import static net.thenotfish.alkimicraft.wonders.AshWonders.*;

/** One scheduled tick per colony. The crown itself saves the cursor, not every segment. */
public final class PioneerCrown extends Block {
    // 16 pulses per age. The last age has two extra values for ripe and already harvested.
    static final IntProperty PULSE = IntProperty.of("pulse", 0, 17);
    static final IntProperty WET = IntProperty.of("damp", 0, 4);
    private static final int INTERVAL = 240;
    private final boolean organ;

    PioneerCrown(boolean organ) {
        super(Settings.create().nonOpaque().noCollision().strength(.25f).sounds(BlockSoundGroup.GRASS));
        this.organ = organ;
        setDefaultState(getDefaultState().with(AGE_3, 0).with(PULSE, 0).with(WET, 0));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE_3, PULSE, WET);
    }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView w, BlockPos pos, ShapeContext ctx) {
        int age = state.get(AGE_3);
        int margin = Math.max(0, 5 - 2 * age);
        return createCuboidShape(margin, 0, margin, 16 - margin, organ ? 4 + age * 4 : 4 + age * 2, 16 - margin);
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        var w = ctx.getWorld();
        var p = ctx.getBlockPos();
        if (w.getRegistryKey() == AlkimiCraft.WORLD_KEY && w.isAir(p) && loose(w.getBlockState(p.down()))
                && w.getTopY(Heightmap.Type.WORLD_SURFACE, p.getX(), p.getZ()) == p.getY()) return getDefaultState();
        if (ctx.getPlayer() != null && !w.isClient()) ctx.getPlayer().sendMessage(Text.translatable("wonder.site"), true);
        return null;
    }

    @Override protected void onBlockAdded(BlockState state, World w, BlockPos p, BlockState old, boolean notify) {
        if (w instanceof ServerWorld server && !old.isOf(this)) server.scheduleBlockTick(p, this, 80);
    }

    static int steps(BlockState state) {
        return state.get(AGE_3) * 16 + state.get(PULSE);
    }

    static BlockState at(BlockState state, int n) {
        int age = Math.min(3, n / 16);
        return state.with(AGE_3, age).with(PULSE, n - age * 16);
    }

    @Override public void scheduledTick(BlockState state, ServerWorld w, BlockPos p, Random random) {
        if (w.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        var air = DryClimate.get(w).report(w, p);
        advance(w, p, state, air.humidity(), AshWind.strength(w, p));
    }

    void advance(ServerWorld w, BlockPos p, BlockState state, float humidity, float wind) {
        int n = steps(state), damp = state.get(WET);
        var soil = w.getBlockState(p.down());
        if (n == 0 ? !loose(soil) : !soil.isOf(organ ? CHANNEL : ROOT)) damp = 4;
        if (damp == 4) {
            // Dry skeletons remain. Revisit the tips slowly, without a network search.
            if (!organ || n == 0) {
                w.removeBlock(p, false);
                return;
            }
            int last = Math.min(n, WonderGrowth.STEPS) - 1;
            WonderGrowth.wilt(w, p, last);
            w.setBlockState(p, at(state.with(WET, 4), last), Block.NOTIFY_LISTENERS);
            w.scheduleBlockTick(p, this, 30);
            return;
        }
        int delay = INTERVAL;
        if (humidity >= .82f) {
            damp++;
            delay = 600;
        } else if (DryClimate.exposed(w, p)) {
            damp = Math.max(0, damp - 1);
            if (n < WonderGrowth.STEPS) {
                WonderGrowth.grow(w, p, organ, n);
                state = at(state, n + 1);
                // Wind drives the pipes. A sheltered colony grows, but more slowly.
                if (organ && wind < .15f) delay *= 2;
                if (humidity > .65f) delay *= 2;
            } else if (!organ && wind > .53f && humidity < .45f) {
                drift(w, p, AshWind.forecast(w.getTime()), w.random);
            }
        }
        w.setBlockState(p, state.with(WET, damp), Block.NOTIFY_LISTENERS);
        w.scheduleBlockTick(p, this, delay);
    }

    // Around a mature tree, move loose surface ash downwind onto another open ash bank.
    // Never excavate below the crown's root zone or bury creatures, plants or buildings.
    static void drift(ServerWorld w, BlockPos p, AshWind.Weather wind, Random rng) {
        for (int i = 0; i < 4; i++) {
            var a = p.add(rng.nextInt(15) - 7, 0, rng.nextInt(15) - 7);
            int range = 10 + rng.nextInt(6);
            var b = a.add((int)Math.round(wind.x() * range), 0, (int)Math.round(wind.z() * range));
            if (!w.isChunkLoaded(a) || !w.isChunkLoaded(b)) continue;
            var from = w.getTopPosition(Heightmap.Type.WORLD_SURFACE, a).down();
            var to = w.getTopPosition(Heightmap.Type.WORLD_SURFACE, b);
            if (from.getY() < p.getY() - 14 || from.getY() >= p.getY() || to.getY() > p.getY() + 1
                    || to.getY() + 1 >= w.getTopY() || !w.getWorldBorder().contains(from)
                    || !w.getWorldBorder().contains(to) || !loose(w.getBlockState(from))
                    || !loose(w.getBlockState(to.down())) || !w.isAir(to)
                    || !w.getOtherEntities(null, new net.minecraft.util.math.Box(to)).isEmpty()) continue;
            var ash = w.getBlockState(from);
            int flags = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
            if (w.setBlockState(to, ash, flags) && !w.setBlockState(from, Blocks.AIR.getDefaultState(), flags))
                w.setBlockState(to, Blocks.AIR.getDefaultState(), flags);
        }
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        if (world instanceof ServerWorld w) {
            int n = steps(state);
            var air = DryClimate.get(w).report(w, pos);
            String key;
            if (state.get(WET) == 4) key = "spent";
            else if (n == WonderGrowth.STEPS && !player.isSneaking() && player.canModifyBlocks()
                    && w.canPlayerModifyAt(player, pos) && w.setBlockState(pos, at(state, n + 1), Block.NOTIFY_LISTENERS)) {
                player.getInventory().offerOrDrop(new net.minecraft.item.ItemStack(organ ? ORGAN_SEED : TREE_SEED, 2));
                key = "picked";
            } else if (n == WonderGrowth.STEPS) key = "ripe";
            else if (state.get(WET) > 0 || air.humidity() >= .82f) key = "wet";
            else if (!DryClimate.exposed(w, pos)) key = "roof";
            else if (n > WonderGrowth.STEPS) key = "mature";
            else key = organ ? "pipes" : "branches";
            player.sendMessage(Text.translatable("wonder." + key, Math.min(100, n * 100 / WonderGrowth.STEPS),
                    Math.round(air.humidity() * 100)), true);
        }
        return ActionResult.success(world.isClient());
    }
}
