package net.thenotfish.alkimicraft.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.ParticlesMode;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.Sieve;

/** Ash settles through the mesh. Fine earth follows the cross-draft out to the receiving net. */
public final class SortingGrain extends SpriteBillboardParticle {
    private static final Identifier ASH = AlkimiCraft.id("block/sieve_ash");
    private static final Identifier EARTH = AlkimiCraft.id("block/sieve_fines");

    private SortingGrain(ClientWorld world, Vec3d start, int stage, int dx, int dz, boolean drifting) {
        super(world, start.x, start.y, start.z);
        boolean stand = stage == Sieve.READY;
        var texture = drifting || stage == Sieve.COARSE ? EARTH : ASH;
        setSprite(MinecraftClient.getInstance().getSpriteAtlas(SpriteAtlasTexture.BLOCK_ATLAS_TEXTURE).apply(texture));
        scale = (drifting ? .019f : .013f) + random.nextFloat() * .013f;
        // Vertex colour components must fit in an unsigned byte.
        float light = 1f - random.nextFloat() * (drifting ? .11f : .22f);
        setColor(light, light, light);
        // The collision shapes include open areas of both meshes.
        collidesWithWorld = false;
        velocityMultiplier = 1;
        age = -random.nextInt(stand ? 7 : 3);
        if (drifting) {
            double length = Math.hypot(dx, dz);
            maxAge = 9 + (int) (2.5 * length) + random.nextInt(3);
            double fraction = (1 - .10 / length) / maxAge;
            gravityStrength = .035f;
            setVelocity(dx * fraction, random.nextDouble() * .026 - .02, dz * fraction);
        } else if (stand) {
            maxAge = 5;
            gravityStrength = .68f;
            setVelocity(dx * .008, -.022, dz * .008);
        } else {
            maxAge = 5;
            gravityStrength = .43f;
            setVelocity(random.nextGaussian() * .019, .018, random.nextGaussian() * .019);
        }
    }

    @Override public void tick() {
        if (age < 0) age++;
        else super.tick();
    }

    @Override public float getSize(float delta) { return age < 0 ? 0 : scale; }
    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.TERRAIN_SHEET; }

    /** A few grains escape a full sieve on each gust, tracing the path through the frame. */
    public static void drift(BlockPos pos, int dx, int dz) {
        var client = MinecraftClient.getInstance();
        if (client.world == null || client.options.getParticles().getValue() == ParticlesMode.MINIMAL
                || dx == 0 && dz == 0) return;
        for (int i = 0; i < 3; i++) {
            var start = Vec3d.ofBottomCenter(pos).add(.12 * (client.world.random.nextDouble() - .5),
                    .63 + .1 * client.world.random.nextDouble(), .12 * (client.world.random.nextDouble() - .5));
            client.particleManager.addParticle(new SortingGrain(client.world, start, Sieve.READY, dx, dz, true));
        }
    }

    static void scatter(BlockPos pos, int stage, int dx, int dz) {
        var client = MinecraftClient.getInstance();
        var world = client.world;
        var mode = client.options.getParticles().getValue();
        if (world == null || mode == ParticlesMode.MINIMAL || client.player == null
                || !client.player.getPos().isInRange(pos.toCenterPos(), 24)) return;
        boolean stand = stage == Sieve.READY;
        if (stand && dx == 0 && dz == 0) return;
        int count = stand ? 64 : 20;
        if (mode == ParticlesMode.DECREASED) count /= 3;
        double height = stand ? .70 : stage == Sieve.BATCH ? .43 : .23;
        for (int i = 0; i < count; i++) {
            var rng = world.random;
            double width = stand ? .22 : .6;
            var start = Vec3d.ofBottomCenter(pos).add((rng.nextDouble() - .5) * width,
                    height + rng.nextDouble() * .06, (rng.nextDouble() - .5) * width);
            client.particleManager.addParticle(new SortingGrain(world, start, stage, dx, dz, stand && i % 3 != 0));
        }
    }
}
