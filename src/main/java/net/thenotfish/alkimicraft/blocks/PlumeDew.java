package net.thenotfish.alkimicraft.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.IntProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.GameRules;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.DryClimate;
import static net.minecraft.state.property.Properties.AGE_3;

/** A mature plume holds at most one drop. Cutting it costs the same regrowth as sticks. */
public final class PlumeDew extends AshPioneer {
    public static final IntProperty BEADS = IntProperty.of("beads", 0, 6);

    public PlumeDew() {
        super(Kind.PLUMEGRASS);
        setDefaultState(getDefaultState().with(BEADS, 0));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        super.appendProperties(builder);
        builder.add(BEADS);
    }

    private static boolean clustered(ServerWorld world, BlockPos pos) {
        int stems = 0;
        for (var p : BlockPos.iterate(pos.add(-2, -1, -2), pos.add(2, 1, 2))) {
            if (!world.isChunkLoaded(p)) continue;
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
        if (air.humidity() < .35f) return "dry";
        if (air.temperature() > 40) return "hot";
        return "forming";
    }

    public static void observe(ServerWorld world, BlockPos pos, DryClimate.Report air) {
        var state = world.getBlockState(pos);
        if (!state.isOf(BlockInit.PLUMEGRASS) || state.get(AGE_3) != 3 || state.get(BEADS) == 6) return;
        int n = state.get(BEADS);
        if (air.humidity() < .35f || air.temperature() > 40) {
            if (n > 0) world.setBlockState(pos, state.with(BEADS, n - 1), Block.NOTIFY_LISTENERS);
        } else if (DryClimate.exposed(world, pos) && clustered(world, pos)) {
            int gain = air.humidity() >= .60f && air.temperature() <= 33 ? 2 : 1;
            world.setBlockState(pos, state.with(BEADS, Math.min(6, n + gain)), Block.NOTIFY_LISTENERS);
        }
    }

    @Override protected void inspect(ServerWorld world, BlockPos pos, BlockState state, PlayerEntity player) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY || state.get(AGE_3) < 3) {
            super.inspect(world, pos, state, player);
            return;
        }
        var air = DryClimate.get(world).report(world, pos);
        String status = state.get(BEADS) == 6 ? "ready" : need(world, pos, air);
        player.sendMessage(Text.translatable("soot." + status, state.get(BEADS),
                Math.round(air.humidity() * 100), Math.round(air.temperature())), true);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        // Checking a forming bead should not accidentally cut the stalk.
        if (state.get(BEADS) > 0 && state.get(BEADS) < 6 && player.getMainHandStack().isEmpty()) {
            if (world instanceof ServerWorld server) inspect(server, pos, state, player);
            return ActionResult.success(world.isClient());
        }
        if (state.get(BEADS) < 6 || state.get(AGE_3) != 3
                || !(player.getMainHandStack().isEmpty() || player.getMainHandStack().isOf(ItemInit.SOOT_DEW))
                || player.isSneaking() || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos))
            return super.onUse(state, world, pos, player, hit);
        if (world instanceof ServerWorld server) {
            server.setBlockState(pos, state.with(BEADS, 0).with(AGE_3, 1));
            server.scheduleBlockTick(pos, this, delay(server, pos) * 20);
            player.getInventory().offerOrDrop(ItemInit.SOOT_DEW.getDefaultStack());
            player.sendMessage(Text.translatable("soot.picked", player.getInventory().count(ItemInit.SOOT_DEW)), true);
        }
        return ActionResult.success(world.isClient());
    }
}
