package net.thenotfish.alkimicraft.client;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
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
import net.minecraft.world.LightType;
import net.thenotfish.alkimicraft.AlkimiCraft;
import org.joml.Vector3f;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class DustWeather {
    private static final DustParticleEffect SAND = new DustParticleEffect(new Vector3f(.95f, .72f, .42f), .65f);
    private static final java.util.Random WIND = new java.util.Random();
    private static float exposure, storm;
    private static int preview = -1;
    private static WindLoop loop;

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(DustWeather::tick);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> {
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

    // World age is shared by clients and independent of sleep and /time set.
    private static float forecast(long time) {
        long cycle = time / 18000;
        long hash = MathHelper.hashCode((int) cycle, 17, 43);
        int start = 2400 + Math.floorMod(hash, 9600);
        int duration = 1800 + Math.floorMod(hash >> 16, 1800);
        int elapsed = (int) (time % 18000) - start;
        return MathHelper.clamp(Math.min(elapsed, duration - elapsed) / 360f, 0, 1);
    }

    public static float exposure() { return exposure; }
    public static float storm() { return storm; }

    private static void tick(MinecraftClient client) {
        var world = client.world;
        if (world == null || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) {
            preview = -1;
            storm = exposure = 0;
            return;
        }
        if (client.isPaused()) return;
        var camera = client.gameRenderer.getCamera();
        var pos = camera.getBlockPos();
        float light = world.getLightLevel(LightType.SKY, pos);
        float outside = camera.getSubmersionType() == CameraSubmersionType.NONE
                ? MathHelper.clamp((light - 9) / 6, 0, 1) : 0;
        exposure += (outside - exposure) * .15f;
        float target = preview < 0 ? forecast(world.getTime()) : preview;
        storm += MathHelper.clamp(target - storm, -.025f, .025f);
        float strength = exposure * storm;
        if (strength > .04f && (loop == null || loop.isDone())) {
            loop = new WindLoop();
            client.getSoundManager().play(loop);
        }
        ParticlesMode mode = client.options.getParticles().getValue();
        if (mode == ParticlesMode.MINIMAL || outside == 0) return;
        var eye = camera.getPos();
        float rate = (.15f + strength * 16) * (mode == ParticlesMode.DECREASED ? .4f : 1);
        double speed = .16 + strength * (.57 + .13 * Math.sin(world.getTime() * .09));
        int count = (int) (rate + WIND.nextFloat());
        for (int i = 0; i < count; i++) {
            double x = eye.x + WIND.nextDouble() * 19 - 13;
            double y = eye.y + WIND.nextDouble() * 7 - 2;
            double z = eye.z + WIND.nextDouble() * 18 - 10;
            var origin = BlockPos.ofFloored(x, y, z);
            if (!world.isAir(origin) || !world.isSkyVisible(origin)) continue;
            var dust = client.particleManager.addParticle(SAND, x, y, z, 0, 0, 0);
            if (dust != null) {
                float shade = .69f + WIND.nextFloat() * .28f;
                dust.setColor(shade, shade * .74f, shade * .46f);
                dust.setVelocity(speed, WIND.nextGaussian() * .035, speed * .28);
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
            float strength = exposure * storm;
            if (strength < .015f) setDone();
            volume = .38f * strength;
            pitch = .62f + .18f * strength;
        }
    }
}
