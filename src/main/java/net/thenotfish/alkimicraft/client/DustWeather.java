package net.thenotfish.alkimicraft.client;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.sound.MovingSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.AlkimiCraft;
import org.joml.Vector3f;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class DustWeather {
    private static final DustParticleEffect ASH = new DustParticleEffect(new Vector3f(.38f, .38f, .42f), .65f);
    private static final java.util.Random WIND = new java.util.Random();
    private static float exposure, storm, localWind;
    private static boolean meter;
    private static DryClimate.Report report;
    private static DryClimate.RainField field;
    private static float clarity, rain;
    private static Text windLine = Text.empty();
    private static int preview = -1;
    private static WindLoop loop;

    public static void init() {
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
            dispatcher.register(literal("alkiwind").executes(ctx -> {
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

    public static Text conditions() {
        if (report == null) return Text.translatable("climate.alkimicraft.observe");
        return Text.translatable("climate.alkimicraft.reading", Math.round(report.temperature()),
                Math.round(100 * report.humidity()), Math.round(100 * report.rain()));
    }

    public static Vec3d tint(Vec3d original, boolean fog) {
        var world = MinecraftClient.getInstance().world;
        if (world == null || world.getRegistryKey() != AlkimiCraft.WORLD_KEY || report == null) return original;
        float light = world.getSkyBrightness(1);
        var clear = fog ? new Vec3d(.54, .60, .61) : new Vec3d(.25, .45, .62);
        var cloud = fog ? new Vec3d(.38, .40, .35) : new Vec3d(.22, .26, .26);
        return original.lerp(clear.multiply(light), clarity * (1 - storm))
                .lerp(cloud.multiply(light), rain);
    }

    private static void tick(MinecraftClient client) {
        var world = client.world;
        if (world == null || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) {
            preview = -1;
            storm = exposure = localWind = 0;
            meter = false;
            report = null;
            field = null;
            clarity = rain = 0;
            windLine = Text.empty();
            return;
        }
        if (client.isPaused()) return;
        if (report != null) {
            clarity += (.32f * report.ground() + .68f * report.cover() - clarity) * .05f;
            rain += ((preview < 0 ? report.rain() : 0) - rain) * .09f;
        }
        var camera = client.gameRenderer.getCamera();
        var pos = camera.getBlockPos();
        var actual = AshWind.forecast(world.getTime());
        float target = preview < 0 ? actual.storm() : preview;
        storm += MathHelper.clamp(target - storm, -.025f, .025f);
        var weather = new AshWind.Weather(actual.angle(), actual.breeze(), storm);
        float outside = camera.getSubmersionType() == CameraSubmersionType.NONE
                ? AshWind.exposure(world, pos, weather) : 0;
        exposure += (outside - exposure) * .15f;
        localWind = exposure * weather.openWind(pos.getY());
        if (meter && client.player != null && (world.getTime() % 10 == 0 || windLine.getString().isEmpty())) {
            var feet = client.player.getBlockPos();
            int local = Math.round(100 * AshWind.strength(world, feet, actual));
            int open = Math.round(100 * actual.openWind(feet.getY()));
            int degrees = (int) Math.round(Math.toDegrees(actual.angle()));
            var phase = Text.translatable("wind.alkimicraft." + (actual.storm() > 0 ? "storm"
                    : report != null && report.rain() > .01f ? "rain" : "clear"));
            windLine = Text.translatable("wind.alkimicraft.reading", phase, degrees, local, open);
        }
        if (localWind > .04f && (loop == null || loop.isDone())) {
            loop = new WindLoop();
            client.getSoundManager().play(loop);
        }
        ParticlesMode mode = client.options.getParticles().getValue();
        if (mode == ParticlesMode.MINIMAL || camera.getSubmersionType() != CameraSubmersionType.NONE) return;
        var eye = camera.getPos();
        float amount = mode == ParticlesMode.DECREASED ? .4f : 1;
        int drops = preview < 0 && field != null && field.rates().length != 0 ? (int) (amount * 105) : 0;
        for (int i = 0; i < drops; i++) {
            double x = eye.x + WIND.nextDouble() * 24 - 12;
            double z = eye.z + WIND.nextDouble() * 24 - 12;
            float local = field.at(MathHelper.floor(x), MathHelper.floor(z));
            if (local <= .01f || WIND.nextFloat() >= local) continue;
            int floor = world.getTopY(Heightmap.Type.WORLD_SURFACE, MathHelper.floor(x), MathHelper.floor(z));
            double y = eye.y + WIND.nextDouble() * 8 + 3;
            if (y > floor) client.particleManager.addParticle(new SootRain(world, x, y, z,
                    localWind * weather.x() * .35, localWind * weather.z() * .35));
        }
        if (outside == 0) return;
        float rate = localWind * (.8f + storm * 15.2f) * amount * (1 - rain) * (1 - clarity * .8f);
        double speed = .7 * localWind;
        int count = (int) (rate + WIND.nextFloat());
        for (int i = 0; i < count; i++) {
            double x = eye.x + WIND.nextDouble() * 19 - 9.5 - 4 * weather.x();
            double y = eye.y + WIND.nextDouble() * 7 - 2;
            double z = eye.z + WIND.nextDouble() * 18 - 9 - 4 * weather.z();
            var origin = BlockPos.ofFloored(x, y, z);
            if (!world.isAir(origin) || !world.isSkyVisible(origin)) continue;
            var dust = client.particleManager.addParticle(ASH, x, y, z, 0, 0, 0);
            if (dust != null) {
                float shade = .22f + WIND.nextFloat() * .29f;
                dust.setColor(shade, shade, shade * 1.08f);
                dust.setVelocity(speed * weather.x(), WIND.nextGaussian() * .035 - .025, speed * weather.z());
                dust.setMaxAge(16 + WIND.nextInt(12));
            }
        }
    }

    private static final class WindLoop extends MovingSoundInstance {
        WindLoop() {
            super(SoundEvents.ITEM_ELYTRA_FLYING, SoundCategory.WEATHER, SoundInstance.createRandom());
            repeat = relative = true;
            attenuationType = AttenuationType.NONE;
            tick();
        }

        @Override public void tick() {
            float strength = localWind;
            if (strength < .015f) setDone();
            volume = .38f * strength * strength;
            pitch = .62f + .18f * strength;
        }
    }
}
