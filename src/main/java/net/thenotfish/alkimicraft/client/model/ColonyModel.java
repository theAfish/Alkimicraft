package net.thenotfish.alkimicraft.client.model;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
import net.fabricmc.fabric.api.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.renderer.v1.mesh.QuadEmitter;
import net.fabricmc.fabric.api.renderer.v1.model.ForwardingBakedModel;
import net.fabricmc.fabric.api.renderer.v1.render.RenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.render.model.BakedModel;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.util.ModelIdentifier;
import net.minecraft.client.util.SpriteIdentifier;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.MatConnections;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Draw runners behind the existing cutout, preserving each plant's growth
 * markings and resource-pack variations. No per-frame block entity renderer. */
public final class ColonyModel extends ForwardingBakedModel {
    private final Sprite runners;
    // Rotate texture coordinates in the plane of the patch, including vertical
    // walls. Let blockstate variants choose the cindermoss rotation as before.
    private static final RenderContext.QuadTransform[] TURNS = {
            q -> true, q -> turn(q, 1), q -> turn(q, 2), q -> turn(q, 3)
    };

    private static boolean turn(MutableQuadView quad, int n) {
        for (int j = 0; j < n; j++) {
            float u = quad.u(0), v = quad.v(0);
            for (int i = 0; i < 3; i++) quad.uv(i, quad.u(i + 1), quad.v(i + 1));
            quad.uv(3, u, v);
        }
        return true;
    }

    private ColonyModel(BakedModel original, Sprite runners) {
        super(original);
        this.runners = runners;
    }

    public static void init() {
        ModelLoadingPlugin.register(context -> context.modifyModelAfterBake().register((model, bake) -> {
            var key = bake.topLevelId();
            if (model == null || key == null || !key.id().getNamespace().equals(AlkimiCraft.MOD_ID)
                    || key.variant().equals(ModelIdentifier.INVENTORY_VARIANT)) return model;
            String name = key.id().getPath();
            if (!name.equals("cindermoss") && !name.equals("rock_lichen") && !name.equals("sand_crust")) return model;
            var sprite = new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE,
                    AlkimiCraft.id("block/colonies/" + name));
            return new ColonyModel(model, bake.textureGetter().apply(sprite));
        }));
    }

    @Override public boolean isVanillaAdapter() { return false; }

    @Override public void emitBlockQuads(BlockRenderView view, BlockState state, BlockPos pos,
                                         Supplier<Random> random, RenderContext context) {
        long seed = state.getRenderingSeed(pos);
        int rotation = state.isOf(BlockInit.CINDERMOSS) ? 0 : (int) (seed >>> 19) & 3;
        if (rotation != 0) context.pushTransform(TURNS[rotation]);
        try {
            super.emitBlockQuads(view, state, pos, random, context);
        } finally {
            if (rotation != 0) context.popTransform();
        }

        int links = MatConnections.read(view, pos, state);
        if (links == 0) return;
        var face = MatConnections.face(state);
        var u = MatConnections.uAxis(face);
        var v = MatConnections.vAxis(face);
        // Each quadrant runs from the centre to one corner of the attached face.
        // Reverse the winding for mirrored quadrants and for the opposite wall.
        boolean positive = face.getDirection() == Direction.AxisDirection.POSITIVE;
        boolean reverse = (face.getAxis() == Direction.Axis.Z) != positive;
        for (int q = 0; q < 4; q++) {
            int tile = MatConnections.tile(links, q);
            if (tile == 0) continue;
            int variation = (int) (seed >>> (q * 4)) & 3;
            int index = tile + 32 * variation;
            float du = (q & 1) - .5f, dv = (q >> 1) - .5f;
            boolean flip = reverse ^ (du * dv < 0);
            QuadEmitter quad = context.getEmitter().nominalFace(face).colorIndex(0);
            for (int i = 0; i < 4; i++) {
                int corner = flip ? (4 - i) & 3 : i;
                int a = corner == 1 || corner == 2 ? 1 : 0;
                int b = corner >= 2 ? 1 : 0;
                quad.pos(i, coord(face.getOffsetX(), u.getOffsetX(), v.getOffsetX(), a * du, b * dv),
                        coord(face.getOffsetY(), u.getOffsetY(), v.getOffsetY(), a * du, b * dv),
                        coord(face.getOffsetZ(), u.getOffsetZ(), v.getOffsetZ(), a * du, b * dv));
                float s = ((index & 15) + .002f + a * .996f) / 16;
                float t = ((index >> 4) + .002f + b * .996f) / 8;
                quad.uv(i, runners.getFrameU(s), runners.getFrameV(t)).color(i, -1);
            }
            quad.emit();
        }
    }

    private static float coord(int normal, int u, int v, float a, float b) {
        return .5f - normal * (.5f - .15f / 16) + u * a + v * b;
    }
}
