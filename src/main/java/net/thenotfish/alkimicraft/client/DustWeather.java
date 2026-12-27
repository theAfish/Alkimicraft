package net.thenotfish.alkimicraft.client;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.minecraft.world.RaycastContext;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.BrushBarrier;
import net.thenotfish.alkimicraft.blocks.PlantVitality;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.weather.AshStorm;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.weather.WindCues;
import net.thenotfish.alkimicraft.weather.SkyOptics;
import org.joml.Vector3f;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class DustWeather {
    private static final DustParticleEffect ASH = new DustParticleEffect(new Vector3f(.38f, .38f, .42f), .65f);
    private static final Text EMPTY_LINE = Text.empty();
    private static final String[] COMPASS = {"n", "ne", "e", "se", "s", "sw", "w", "nw"};
    private static final java.util.Random WIND = new java.util.Random();
    private static float exposure, storm, localWind, footWind;
    private static double upwindX, upwindZ;
    private static boolean meter;
    private static DryClimate.Report report;
    private static DryClimate.RainField field;
    private static float clarity, rain;
    private static Text windLine = EMPTY_LINE;
    private static int preview = -1;
    private static WindLoop loop;

    public static void init() {
        ClimateOverlay.init();
        ClientPlayNetworking.registerGlobalReceiver(DryClimate.Report.ID, (snapshot, context) -> {
            var world = context.client().world;
            if (world != null && world.getRegistryKey() == AlkimiCraft.WORLD_KEY) report = snapshot;
        });
        ClientPlayNetworking.registerGlobalReceiver(DryClimate.RainField.ID, (grid, context) -> {
            var world = context.client().world;
            if (world != null && world.getRegistryKey() == AlkimiCraft.WORLD_KEY) field = grid;
        });
        ClientTickEvents.END_CLIENT_TICK.register(DustWeather::tick);
        HudRenderCallback.EVENT.register((g, delta) -> {
            var client = MinecraftClient.getInstance();
            if (!meter || client.options.hudHidden || client.currentScreen != null || client.world == null
                    || client.world.getRegistryKey() != AlkimiCraft.WORLD_KEY || client.getDebugHud().shouldShowDebugHud()) return;
            var air = conditions();
            var font = client.textRenderer;
            int w = Math.max(font.getWidth(windLine), font.getWidth(air));
            g.fill(5, 5, 16 + w, 33, 0x9b15171a);
            g.fill(5, 5, 7, 33, 0xffd2af6a);
            g.drawTextWithShadow(font, windLine, 11, 9, 0xffffedcb);
            g.drawTextWithShadow(font, air, 11, 21, 0xffb7dad7);
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
            dispatcher.register(literal("alkiwind").requires(s -> s.getPlayer() != null && s.getPlayer().hasPermissionLevel(2)).executes(ctx -> {
                if (ctx.getSource().getWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY) {
                    ctx.getSource().sendFeedback(Text.translatable("wind.alkimicraft.dimension"));
                    return 0;
                }
                meter = !meter;
                if (!meter) ctx.getSource().sendFeedback(Text.translatable("wind.alkimicraft.off"));
                return 1;
            }));
            var command = literal("alkidust");
            for (String mode : new String[]{"auto", "clear", "storm"}) {
                command.then(literal(mode).executes(ctx -> {
                    if (ctx.getSource().getWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY) return 0;
                    preview = mode.equals("auto") ? -1 : mode.equals("storm") ? 1 : 0;
                    ctx.getSource().sendFeedback(Text.literal("The Dry · " + mode));
                    return 1;
                }));
            }
            dispatcher.register(command);
        });
    }

    public static float exposure() { return exposure; }
    public static float storm() { return storm; }
    public static float rain() { return rain; }
    public static float clarity() { return clarity; }

    // Particle placement uses the current column. Only the broad haze and
    // sound transitions are allowed to lag a change in the weather.
    static float rainAt(double x, double z) {
        return field == null || preview >= 0 ? 0 : field.at(MathHelper.floor(x), MathHelper.floor(z));
    }

    public static Text conditions() {
        var player = MinecraftClient.getInstance().player;
        if (report == null || player == null) return Text.translatable("climate.alkimicraft.observe");
        return Text.translatable("climate.alkimicraft.reading", Math.round(report.temperature()),
                Math.round(100 * report.humidity()), Math.round(100 * rainAt(player.getX(), player.getZ())));
    }

    public static Vec3d tint(Vec3d original, boolean fog) {
        var world = MinecraftClient.getInstance().world;
        if (world == null || world.getRegistryKey() != AlkimiCraft.WORLD_KEY || report == null) return original;
        float light = world.getSkyBrightness(1);
        return SkyOptics.tint(original, fog, light, clarity, storm, rain);
    }

    private static void reset() {
        preview = -1;
        storm = exposure = localWind = footWind = 0;
        meter = false;
        report = null;
        field = null;
        clarity = rain = 0;
        windLine = EMPTY_LINE;
    }

    private static void updateClimate(MinecraftClient client) {
        if (report == null) return;
        clarity = SkyOptics.follow(clarity, report.clarity());
        float here = client.player == null ? 0 : rainAt(client.player.getX(), client.player.getZ());
        rain = here <= .01f ? 0 : rain + (here - rain) * .09f;
    }

    private static void tick(MinecraftClient client) {
        var world = client.world;
        if (world == null || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) {
            reset();
            return;
        }
        if (client.isPaused()) return;
        updateClimate(client);
        var camera = client.gameRenderer.getCamera();
        var pos = camera.getBlockPos();
        long time = world.getTime();
        var actual = AshWind.forecast(time);
        // Preview and smoothing apply to the camera. Wind at the player and
        // shelter from obstacles must still use the actual forecast.
        float target = preview < 0 ? actual.storm() : preview;
        storm += MathHelper.clamp(target - storm, -.025f, .025f);
        var weather = new AshWind.Weather(actual.angle(), actual.breeze(), storm);
        boolean inAir = camera.getSubmersionType() == CameraSubmersionType.NONE;
        float outside = inAir ? AshWind.exposure(world, pos, weather) : 0;
        float grit = 0;
        if (inAir && storm > 0 && client.player != null && AshStorm.severe(time)) {
            float body = AshStorm.exposure(world, client.player.getPos(), client.player.getHeight(), actual);
            grit = storm * body * (1 - rain);
            outside = MathHelper.lerp(storm, outside, body);
        }
        exposure += (outside - exposure) * .15f;
        localWind = exposure * weather.openWind(pos.getY());
        // Camera-height haze can pass over a brush grid. Sound and drifting
        // grains sample the same near-ground wind experienced by the crop.
        var feetPos = client.player != null && camera.getFocusedEntity() == client.player
                ? client.player.getBlockPos() : pos;
        float ground = inAir ? AshWind.strength(world, feetPos, actual) : 0;
        float audible = grit > 0 ? MathHelper.lerp(storm, ground, grit) : ground;
        footWind += .22f * (audible - footWind);
        var eye = camera.getPos();
        double dx = actual.x(), dz = actual.z();
        upwindX = eye.x - 3 * dx;
        upwindZ = eye.z - 3 * dz;
        updateMeter(client, actual, ground, time);
        if (footWind > .04f && (loop == null || loop.isDone())) {
            loop = new WindLoop();
            client.getSoundManager().play(loop);
        }

        ParticlesMode mode = client.options.getParticles().getValue();
        if (mode == ParticlesMode.MINIMAL || !inAir) return;
        float amount = mode == ParticlesMode.DECREASED ? .4f : 1;
        if (preview < 0) {
            drift(client, eye, actual, amount);
            spawnRain(client, eye, amount, dx, dz);
        }
        if (grit > .05f && WIND.nextFloat() < amount * grit) spawnStreak(client, eye, dx, dz);
        if (outside != 0) spawnDust(client, eye, amount, dx, dz);
    }

    private static void updateMeter(MinecraftClient client, AshWind.Weather actual, float ground, long time) {
        if (client.player == null || !client.player.hasPermissionLevel(2)) meter = false;
        if (!meter || (time % 10 != 0 && !windLine.getString().isEmpty())) return;
        var feet = client.player.getBlockPos();
        int local = Math.round(100 * ground);
        int open = Math.round(100 * actual.openWind(feet.getY()));
        int degrees = actual.bearing();
        var direction = Text.translatable("wind.alkimicraft." + COMPASS[((degrees + 22) / 45) % 8]);
        var phase = Text.translatable("wind.alkimicraft." + (actual.storm() > 0 ? "storm"
                : rainAt(feet.getX(), feet.getZ()) > .01f ? "rain" : "clear"));
        windLine = Text.translatable("wind.alkimicraft.reading", phase, direction, degrees, local, open);
    }

    private static void spawnRain(MinecraftClient client, Vec3d eye, float amount, double dx, double dz) {
        if (field == null || field.rates().length == 0) return;
        var world = client.world;
        int drops = (int) (amount * 105);
        double vx = localWind * dx * .35, vz = localWind * dz * .35;
        for (int i = 0; i < drops; i++) {
            double x = eye.x + WIND.nextDouble() * 24 - 12;
            double z = eye.z + WIND.nextDouble() * 24 - 12;
            float local = rainAt(x, z);
            if (local <= .01f || WIND.nextFloat() >= local) continue;
            int floor = world.getTopY(Heightmap.Type.WORLD_SURFACE, MathHelper.floor(x), MathHelper.floor(z));
            double y = eye.y + WIND.nextDouble() * 8 + 3;
            if (y > floor) client.particleManager.addParticle(new SootRain(world, x, y, z, vx, vz));
        }
    }

    // Rust-coloured streaks and a low whistle build before abrasion.
    private static void spawnStreak(MinecraftClient client, Vec3d eye, double dx, double dz) {
        var point = eye.add(-2.8 * dx, WIND.nextDouble() - .6, -2.8 * dz);
        if (!client.world.isAir(BlockPos.ofFloored(point))) return;
        // A player outside a window can otherwise spawn streaks inside the room.
        var path = new RaycastContext(eye, point, RaycastContext.ShapeType.COLLIDER,
                RaycastContext.FluidHandling.NONE, client.player);
        if (client.world.raycast(path).getType() != HitResult.Type.MISS) return;
        var streak = client.particleManager.addParticle(ASH, point.x, point.y, point.z, 0, 0, 0);
        if (streak == null) return;
        streak.setColor(.69f, .46f, .29f);
        streak.setVelocity(.66 * dx, -.04, .66 * dz);
        streak.setMaxAge(7);
    }

    private static void spawnDust(MinecraftClient client, Vec3d eye, float amount, double dx, double dz) {
        var world = client.world;
        float rate = localWind * (.8f + storm * 15.2f) * amount * (1 - rain) * (1 - clarity * .8f);
        double speed = .7 * localWind;
        int count = (int) (rate + WIND.nextFloat());
        for (int i = 0; i < count; i++) {
            double x = eye.x + WIND.nextDouble() * 19 - 9.5 - 4 * dx;
            double y = eye.y + WIND.nextDouble() * 7 - 2;
            double z = eye.z + WIND.nextDouble() * 18 - 9 - 4 * dz;
            var origin = BlockPos.ofFloored(x, y, z);
            if (!world.isAir(origin) || !world.isSkyVisible(origin)) continue;
            // Glass roofs let in skylight but keep the airborne ash outside.
            if (world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, origin.getX(), origin.getZ()) > origin.getY())
                continue;
            var dust = client.particleManager.addParticle(ASH, x, y, z, 0, 0, 0);
            if (dust != null) {
                float shade = .22f + WIND.nextFloat() * .29f;
                dust.setColor(shade, shade, shade * 1.08f);
                dust.setVelocity(speed * dx, WIND.nextGaussian() * .035 - .025, speed * dz);
                dust.setMaxAge(16 + WIND.nextInt(12));
            }
        }
    }

    // Two bounded local probes per tick, even during storms. The existing
    // weather field handles high dust. These short tracks show lee pockets.
    private static void drift(MinecraftClient client, Vec3d eye, AshWind.Weather weather, float amount) {
        var world = client.world;
        for (int i = 0; i < 2; i++) {
            double x = eye.x + WIND.nextDouble() * 10 - 5;
            double z = eye.z + WIND.nextDouble() * 10 - 5;
            int bx = MathHelper.floor(x), bz = MathHelper.floor(z);
            if (!world.isChunkLoaded(bx >> 4, bz >> 4)) continue;
            int by = world.getTopY(Heightmap.Type.MOTION_BLOCKING_NO_LEAVES, bx, bz);
            if (Math.abs(by - eye.y) > 4) continue;
            var p = new BlockPos(bx, by, bz);
            var state = world.getBlockState(p);
            if (!state.isAir() && !PlantVitality.tracked(state) && !state.isOf(BlockInit.BRUSH_BARRIER)) continue;
            float wind = AshWind.strength(world, p, weather);
            if (WIND.nextFloat() >= WindCues.chance(wind) * amount * (1 - rain)) continue;
            double height = (BrushBarrier.hasGrid(state) ? .22 : .06)
                    + WIND.nextDouble() * (.08 + .2 * wind);
            var particle = client.particleManager.addParticle(ASH, x, by + height, z, 0, 0, 0);
            if (particle == null) continue;
            float speed = WindCues.drift(wind);
            float shade = .52f + .26f * WIND.nextFloat();
            particle.setColor(shade, shade * .95f, shade * .87f);
            particle.setVelocity(speed * weather.x(), (.01 + .018 * wind) * WIND.nextDouble(), speed * weather.z());
            particle.setMaxAge(7 + WIND.nextInt(5));
        }
    }

    private static final class WindLoop extends MovingSoundInstance {
        WindLoop() {
            super(SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.WEATHER, SoundInstance.createRandom());
            repeat = true;
            relative = false;
            attenuationType = AttenuationType.LINEAR;
            tick();
        }

        @Override public void tick() {
            if (footWind < .015f) {
                setDone();
                return;
            }
            x = upwindX;
            y = MinecraftClient.getInstance().gameRenderer.getCamera().getPos().y;
            z = upwindZ;
            volume = WindCues.volume(footWind);
            pitch = WindCues.pitch(footWind);
            var world = MinecraftClient.getInstance().world;
            if (world != null && AshStorm.severe(world.getTime())) {
                pitch *= 1 - .29f * storm * footWind;
                volume *= 1 + .4f * storm;
            }
        }
    }
}
