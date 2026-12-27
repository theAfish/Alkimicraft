package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.client.model.InvertedRootModel;
import net.thenotfish.alkimicraft.client.model.WindFoldModel;
import net.thenotfish.alkimicraft.weather.AshWind;
import org.joml.Vector3f;

public final class AshWondersClient {
    private static final DustParticleEffect DUST = new DustParticleEffect(new Vector3f(.73f, .69f, .62f), .35f);
    private AshWondersClient() {}

    public static void init() {
        InvertedRootModel.init();
        WindFoldModel.init();
        BlockRenderLayerMap.INSTANCE.putBlocks(RenderLayer.getCutout(), AshWonders.ORGAN, AshWonders.TREE, AshWonders.PIPE);
    }

    static void exhale(BlockPos pos, AshWind.Weather weather, float wind, Random random) {
        var particles = MinecraftClient.getInstance().particleManager;
        for (int i = 0; i < 1 + Math.round(2 * wind); i++) {
            var grain = particles.addParticle(DUST, pos.getX() + .5 + .18 * random.nextDouble(),
                    pos.getY() + .42, pos.getZ() + .42 + .16 * random.nextDouble(), 0, 0, 0);
            if (grain == null) continue;
            double speed = (.05 + random.nextDouble() * .12) * wind;
            grain.setVelocity(speed * weather.x(), .025 + random.nextDouble() * .065, speed * weather.z());
            grain.setMaxAge(13 + random.nextInt(14));
        }
    }
}
