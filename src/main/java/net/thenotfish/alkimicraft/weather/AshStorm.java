package net.thenotfish.alkimicraft.weather;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.WeakHashMap;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.*;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.wonders.WindFold;
import net.thenotfish.alkimicraft.world.LoadedChunks;

/** Windblown grit at body height. A canopy stops rain, but not lateral abrasion. */
public final class AshStorm {
    private AshStorm() {}
    private record Dose(long time, float load) {}
    private static final WeakHashMap<PlayerEntity, Dose> DOSES = new WeakHashMap<>();

    // The more sustained half of the existing fronts carry dangerous dust.
    public static boolean severe(long time) {
        return AshWind.duration(AshWind.front(time)) >= 2700;
    }

    public static float exposure(World world, Vec3d feet, float height, AshWind.Weather wind) {
        var probe = new BlockPos.Mutable();
        return .50f * ray(world, feet, height, wind.angle(), probe)
                + .25f * ray(world, feet, height, wind.angle() - .38, probe)
                + .25f * ray(world, feet, height, wind.angle() + .38, probe);
    }

    private static float ray(World world, Vec3d feet, float h, double angle, BlockPos.Mutable p) {
        double dx = Math.cos(angle), dz = Math.sin(angle);
        double step = 1 / Math.max(Math.abs(dx), Math.abs(dz));
        int floor = MathHelper.floor(feet.y);
        int top = MathHelper.floor(feet.y + .88 * h);
        float ankle = 1, waist = 1, face = 1;
        float ankleFolds = 1, waistFolds = 1, faceFolds = 1;
        for (int i = 1; i <= 6; i++) {
            double x = feet.x - dx * step * i, z = feet.z - dz * step * i;
            p.set(x, feet.y, z);
            if (!LoadedChunks.contains(world, p)) break;
            float falloff = 1 - (i - 1) * .15f;
            for (int y = floor; y <= top; y++) {
                p.setY(y);
                var state = world.getBlockState(p);
                if (state.isAir()) continue;
                if (WindFold.matches(state)) {
                    float through = WindFold.transmission(state, p, i, dx, dz);
                    double low = y - feet.y;
                    double high = low + WindFold.height(state, p);
                    if (low <= .08 * h && high > .08 * h) ankleFolds = WindFold.combine(ankleFolds, through);
                    if (low <= .50 * h && high > .50 * h) waistFolds = WindFold.combine(waistFolds, through);
                    if (low <= .88 * h && high > .88 * h) faceFolds = WindFold.combine(faceFolds, through);
                    continue;
                }
                if (BrushBarrier.hasGrid(state)) {
                    if (y == floor && i <= 3) {
                        float through = 1 - BrushBarrier.shelter(state, i, dx, dz);
                        double lip = floor + 3.0 / 16 - feet.y;
                        if (.08 * h <= lip) ankle = Math.min(ankle, through);
                        if (.50 * h <= lip) waist = Math.min(waist, through);
                        if (.88 * h <= lip) face = Math.min(face, through);
                    }
                    continue;
                }
                var shape = state.getCollisionShape(world, p);
                if (shape.isEmpty()) continue;
                double low = y + shape.getMin(Direction.Axis.Y) - feet.y;
                double high = y + shape.getMax(Direction.Axis.Y) - feet.y;
                float through = 1 - falloff * (state.isOf(BlockInit.STONE_PILE) ? .84f :
                        state.isFullCube(world, p) ? .96f : .66f);
                if (low <= .08 * h && high >= .08 * h) ankle = Math.min(ankle, through);
                if (low <= .50 * h && high >= .50 * h) waist = Math.min(waist, through);
                if (low <= .88 * h && high >= .88 * h) face = Math.min(face, through);
            }
        }
        return .18f * Math.min(ankle, ankleFolds) + .32f * Math.min(waist, waistFolds)
                + .50f * Math.min(face, faceFolds);
    }

    static void tick(ServerWorld world, boolean running) {
        long now = world.getTime();
        if (!running || now % 5 != 0 || !severe(now)) return;
        var weather = AshWind.forecast(now);
        if (weather.storm() < .45f) return;
        // Overlapping player searches must not process the same item twice,
        // including items that were sheltered or wet on the first pass.
        var checked = new HashSet<ItemEntity>();
        var nearby = new ArrayList<ItemEntity>();
        var climate = DryClimate.get(world);
        for (var player : world.getPlayers()) {
            if (player.isSpectator()) continue;
            if (susceptible(player)) {
                float load = weather.storm() * exposure(world, player.getPos(), player.getHeight(), weather)
                        * (1 - climate.rainAt(player.getBlockPos()));
                abrade(player, now, load);
            }
            nearby.clear();
            world.collectEntitiesByType(EntityType.ITEM, player.getBoundingBox().expand(18, 6, 18),
                    e -> e.isOnGround() && light(e) && !checked.contains(e), nearby, 24);
            for (var e : nearby) {
                checked.add(e);
                if (climate.rainAt(e.getBlockPos()) <= .01f) push(e, weather);
            }
        }
    }

    private static boolean susceptible(PlayerEntity player) {
        return !player.isCreative() && player.isAlive() && !player.isTouchingWater()
                && !player.hasStatusEffect(StatusEffects.SLOW_FALLING);
    }

    static void abrade(PlayerEntity player, long now, float load) {
        var old = DOSES.get(player);
        float prev = old == null || old.time != now - 5 ? 0 : old.load;
        // Four observations per second. A fresh dose requires at least 12 s.
        float total = load > .8f ? prev + load : Math.max(0, prev - 4);
        if (total >= 48) {
            float damage = Math.min(1f, player.getHealth() - 4f);
            if (damage > 0) player.damage(player.getDamageSources().generic(), damage);
            total = 0;
        }
        DOSES.put(player, new Dose(now, total));
    }

    private static boolean light(ItemEntity item) {
        var stack = item.getStack();
        return stack.isOf(ItemInit.PLANT_ASH) || stack.isOf(Items.FEATHER)
                || stack.isOf(Items.STICK) || stack.isOf(Items.STRING);
    }

    static boolean push(ItemEntity item, AshWind.Weather wind) {
        if (wind.storm() < .45f || !light(item) || item.isTouchingWater() || item.isRemoved()) return false;
        var world = item.getWorld();
        var pos = item.getPos();
        double dx = wind.x(), dz = wind.z();
        var to = BlockPos.ofFloored(pos.x + dx, pos.y, pos.z + dz);
        if (!LoadedChunks.contains(world, to) || !world.isAir(to)) return false;
        var floor = to.down();
        if (!world.getBlockState(floor).isSideSolidFullSquare(world, floor, Direction.UP)) return false;
        float force = wind.storm() * exposure(world, pos, item.getHeight(), wind);
        if (force < .42f || item.getVelocity().horizontalLengthSquared() > .01) return false;
        item.addVelocity(.082 * force * dx, 0, .082 * force * dz);
        item.velocityModified = true;
        return true;
    }
}
