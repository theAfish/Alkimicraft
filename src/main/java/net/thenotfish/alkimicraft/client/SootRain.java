package net.thenotfish.alkimicraft.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.thenotfish.alkimicraft.blocks.AshBlock;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Short rain streaks in world space. The tail trails the local wind vector. */
final class SootRain extends SpriteBillboardParticle {
    SootRain(ClientWorld world, double x, double y, double z, double vx, double vz) {
        super(world, x, y, z);
        var powder = BlockInit.ASH_BLOCK.getDefaultState().with(AshBlock.CLEANED, 3);
        setSprite(MinecraftClient.getInstance().getBlockRenderManager().getModels().getModelParticleSprite(powder));
        setVelocity(vx, -1.12 - random.nextDouble() * .31, vz);
        velocityMultiplier = 1;
        maxAge = 18;
        setBoundingBoxSpacing(.02f, .02f);
        setColor(.89f, .97f, .96f);
        setAlpha(.72f);
    }

    @Override public ParticleTextureSheet getType() { return ParticleTextureSheet.TERRAIN_SHEET; }

    @Override public void tick() {
        super.tick();
        // Wind can move a streak across a dry rim after it spawned. Suppress
        // the streak and splash there, including when the shower has ended.
        if (DustWeather.rainAt(x, z) <= .01f) {
            markDead();
            return;
        }
        if (onGround) {
            if (random.nextInt(6) == 0) world.addParticle(ParticleTypes.SPLASH, x, y + .03, z, 0, 0, 0);
            markDead();
        }
    }

    @Override public void buildGeometry(VertexConsumer v, Camera camera, float delta) {
        var eye = camera.getPos();
        float px = (float) (MathHelper.lerp(delta, prevPosX, x) - eye.x);
        float py = (float) (MathHelper.lerp(delta, prevPosY, y) - eye.y);
        float pz = (float) (MathHelper.lerp(delta, prevPosZ, z) - eye.z);
        float yaw = camera.getYaw() * MathHelper.RADIANS_PER_DEGREE;
        float dx = .016f * MathHelper.cos(yaw), dz = .016f * MathHelper.sin(yaw);
        float tx = px - (float) velocityX * .62f, tz = pz - (float) velocityZ * .62f;
        float ty = py - (float) velocityY * .62f;
        int light = getBrightness(delta);
        v.vertex(tx - dx, ty, tz - dz).texture(getMinU(), getMinV()).color(red, green, blue, .12f).light(light);
        v.vertex(tx + dx, ty, tz + dz).texture(getMaxU(), getMinV()).color(red, green, blue, .12f).light(light);
        v.vertex(px + dx, py, pz + dz).texture(getMaxU(), getMaxV()).color(red, green, blue, alpha).light(light);
        v.vertex(px - dx, py, pz - dz).texture(getMinU(), getMaxV()).color(red, green, blue, alpha).light(light);
    }
}
