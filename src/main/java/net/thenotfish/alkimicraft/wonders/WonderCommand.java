package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.world.Heightmap;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.Burial;
import net.thenotfish.alkimicraft.init.BlockInit;

import java.util.Set;
import static net.minecraft.server.command.CommandManager.literal;
import static net.thenotfish.alkimicraft.wonders.AshWonders.*;

/** Explicit creative-only demonstration. Never cut into an existing hill, even in section view. */
public final class WonderCommand {
    private static final int RADIUS = 18;
    private static final int FLAGS = Block.NOTIFY_LISTENERS | Block.FORCE_STATE;
    private WonderCommand() {}

    public static void init() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registries, environment) -> {
            var root = literal("alkiwonder").requires(s -> s.hasPermissionLevel(2));
            for (boolean organ : new boolean[]{true, false}) {
                var species = literal(organ ? "organ" : "tree");
                for (String stage : new String[]{"sprout", "young", "mature", "section"}) {
                    species.then(literal(stage).executes(ctx -> show(ctx.getSource().getPlayerOrThrow(), organ, stage)));
                }
                root.then(species);
            }
            dispatcher.register(root);
        });
    }

    private static int show(ServerPlayerEntity player, boolean organ, String stage) {
        var w = player.getServerWorld();
        if (!player.isCreative() || w.getRegistryKey() != AlkimiCraft.WORLD_KEY) {
            player.sendMessage(Text.translatable("wonder.creative"), false);
            return 0;
        }
        var origin = player.getBlockPos().south(24);
        var site = skySite(w, origin);
        if (site == null) {
            player.sendMessage(Text.translatable("wonder.space"), false);
            return 0;
        }
        boolean section = stage.equals("section");
        int count = switch (stage) { case "sprout" -> 0; case "young" -> 18; default -> WonderGrowth.STEPS; };
        build(w, site, organ, count, section);
        player.getAbilities().flying = true;
        player.sendAbilitiesUpdate();
        boolean close = !section && (!organ || count == 0);
        double y = site.getY() + (section ? (organ ? 1 : -5) : close ? .5 : count < 32 ? 5 : 9);
        int distance = section ? 25 : close ? 3 : count < 32 ? 11 : 22;
        player.teleport(w, site.getX() + .5, y, site.getZ() + .5 - distance,
                Set.of(), 0, section ? 7 : close ? 32 : 22);
        player.sendMessage(Text.translatable("wonder.created", site.toShortString()), false);
        return 1;
    }

    static BlockPos skySite(ServerWorld w, BlockPos origin) {
        // Include camera, substrate, roots and one margin around the furthest shoot.
        var min = origin.add(-20, 0, -26);
        var max = origin.add(20, 0, 20);
        if (!w.getWorldBorder().contains(min) || !w.getWorldBorder().contains(max)
                || !w.isRegionLoaded(min, max)) return null;
        int y = Math.max(128, origin.getY());
        for (var pos : BlockPos.iterate(min, max))
            y = Math.max(y, w.getTopY(Heightmap.Type.WORLD_SURFACE, pos.getX(), pos.getZ()) + 26);
        if (y + 14 >= w.getTopY()) return null;
        var volume = Box.enclosing(min.south(6).withY(y - 23), max.withY(y + 12));
        if (!w.getOtherEntities(null, volume).isEmpty()) return null;
        return origin.withY(y);
    }

    static void build(ServerWorld w, BlockPos p, boolean organ, int count, boolean section) {
        int depth = organ ? 5 : 16;
        for (var q : BlockPos.iterate(p.add(-RADIUS, -depth - 1, -RADIUS), p.add(RADIUS, -1, RADIUS))) {
            w.setBlockState(q, (q.getY() == p.getY() - depth - 1 ? Blocks.STONE : BlockInit.ASH_BLOCK)
                    .getDefaultState(), FLAGS);
        }
        var plant = organ ? ORGAN : TREE;
        w.setBlockState(p, plant.getDefaultState(), FLAGS);
        for (int i = 0; i < count; i++) WonderGrowth.grow(w, p, organ, i);
        w.setBlockState(p, PioneerCrown.at(plant.getDefaultState(), count), FLAGS);
        if (!section) return;
        // Peel only the fresh platform, leaving the solid collar below the crown.
        for (var q : BlockPos.iterate(p.add(-RADIUS, -depth, -RADIUS), p.add(RADIUS, -1, RADIUS))) {
            int x = q.getX() - p.getX(), z = q.getZ() - p.getZ();
            if (z >= 13 + Math.floorMod(x, 4) || q.equals(p.down())) continue;
            var state = w.getBlockState(q);
            if (loose(state)) w.setBlockState(q, Blocks.AIR.getDefaultState(), FLAGS);
            else if (Burial.of(state) == Burial.ASH) w.setBlockState(q, Burial.uncover(state), FLAGS);
        }
    }
}
