package net.thenotfish.alkimicraft.client.model;

import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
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
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.wonders.AshWonders;

/** Shape the living network at chunk mesh time. The underlying block still carries a full ash column. */
public final class InvertedRootModel extends ForwardingBakedModel {
    private static final Direction[] FACES = Direction.values();
    private final Sprite skin, knot, sac;

    private InvertedRootModel(BakedModel original, Sprite skin, Sprite knot, Sprite sac) {
        super(original);
        this.skin = skin;
        this.knot = knot;
        this.sac = sac;
    }

    private static SpriteIdentifier sprite(String name) {
        return new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, AlkimiCraft.id("block/" + name));
    }

    public static void init() {
        ModelLoadingPlugin.register(context -> context.modifyModelAfterBake().register((model, bake) -> {
            var id = bake.topLevelId();
            if (model == null || id == null || !id.id().equals(AlkimiCraft.id("inverted_root"))
                    || id.variant().equals(ModelIdentifier.INVENTORY_VARIANT)) return model;
            var atlas = bake.textureGetter();
            return new InvertedRootModel(model, atlas.apply(sprite("inverted_root")),
                    atlas.apply(sprite("inverted_root_end")), atlas.apply(sprite("inverted_sac")));
        }));
    }

    @Override public boolean isVanillaAdapter() { return false; }

    @Override public void emitBlockQuads(BlockRenderView view, BlockState state, BlockPos pos,
                                         Supplier<Random> random, RenderContext context) {
        long seed = state.getRenderingSeed(pos);
        int links = 0, anchors = 0;
        for (Direction face : FACES) {
            var other = pos.offset(face);
            var neighbor = view.getBlockState(other);
            if (neighbor.isOf(AshWonders.ROOT)) links |= 1 << face.ordinal();
            else if (neighbor.isOf(AshWonders.TREE) || neighbor.isOpaqueFullCube(view, other))
                anchors |= 1 << face.ordinal();
        }
        if (Integer.bitCount(anchors) == 6) return;
        var out = context.getEmitter();
        boolean pendant = view.getBlockState(pos.down()).isAir()
                && (Integer.bitCount(links) <= 1 || (seed & 7) < 4);
        float x = 7.25f + ((seed >> 4) & 3) * .5f;
        float y = pendant ? 10.75f : 7.25f + ((seed >> 6) & 3) * .5f;
        float z = 7.25f + ((seed >> 8) & 3) * .5f;
        float radius = 4.8f + ((seed >> 10) & 3) * .38f;
        var top = new Ring(x, y + 4.9f, z, radius * .58f);
        var shoulder = new Ring(x, y + 2.1f, z, radius);
        var belly = new Ring(x, y - 1.8f, z, radius * .96f);
        var base = new Ring(x, y - 4.7f, z, radius * .61f);
        band(out, Axis.Y, top, shoulder, knot, 0, 5, 0);
        band(out, Axis.Y, shoulder, belly, knot, 5, 11, 0);
        band(out, Axis.Y, belly, base, knot, 11, 16, 0);
        cap(out, top, true, knot, 0);
        cap(out, base, false, knot, 0);
        for (Direction face : FACES) {
            int bit = 1 << face.ordinal();
            if (((links | anchors) & bit) == 0) continue;
            boolean positive = face.getDirection() == Direction.AxisDirection.POSITIVE;
            // Both halves use the seed of the cell on the negative side of the joint.
            long joint = positive ? seed : state.getRenderingSeed(pos.offset(face));
            float width = (links & bit) != 0 ? 3.2f + ((joint >> (12 + 3 * face.getAxis().ordinal())) & 7) * .31f : 4.6f;
            var rim = new Ring(8 + face.getOffsetX() * 8, 8 + face.getOffsetY() * 8, 8 + face.getOffsetZ() * 8, width);
            var core = new Ring(x, y, z, radius * .84f);
            band(out, face.getAxis(), positive ? rim : core, positive ? core : rim, skin,
                    positive ? 8 : 0, positive ? 16 : 8, 0);
        }
        if (pendant) curtain(out, x, y, z, seed);
    }

    // The translucent-looking fringe and filaments fit in the empty cell below.
    private void curtain(QuadEmitter out, float x, float y, float z, long seed) {
        float r = 3.7f + ((seed >> 23) & 7) * .40f;
        float low = .5f - ((seed >> 19) & 7) * .91f;
        float drift = (seed & 8) == 0 ? -.75f : .75f;
        var neck = new Ring(x, y - 3, z, 2.6f);
        var upper = new Ring(x + drift * .5f, 4.8f, z, r * .68f);
        var dome = new Ring(x + drift, 2.7f + low * .45f, z, r);
        var lip = new Ring(x + drift, low, z, r * .73f);
        band(out, Axis.Y, neck, upper, sac, 0, 4, 6);
        band(out, Axis.Y, upper, dome, sac, 4, 8, 13);
        band(out, Axis.Y, dome, lip, sac, 8, 15, 15);
        cap(out, lip, false, sac, 15);
        for (int i = 0; i < 4; i++) {
            float u = lip.x + A[i * 2] * r * .56f;
            float v = lip.z + B[i * 2] * r * .56f;
            float length = 3.5f + ((seed >> (26 + 3 * i)) & 7) * .92f;
            var foot = new Ring(u, low, v, .72f);
            var mid = new Ring(u + drift * 2, low - length * .56f, v + B[i * 2], .38f);
            var tip = new Ring(u + .42f * i, low - length, v - B[i * 2], .15f);
            band(out, Axis.Y, foot, mid, sac, 14, 10, 13);
            band(out, Axis.Y, mid, tip, sac, 10, 6, 11);
        }
    }

    // Local coordinates are sixteenths of a block. The transverse axes cycle in right-handed order.
    private record Ring(float x, float y, float z, float r) {}
    private static final float[] A = {1, .42f, -.42f, -1, -1, -.42f, .42f, 1};
    private static final float[] B = {.42f, 1, 1, .42f, -.42f, -1, -1, -.42f};

    private static void point(QuadEmitter out, int i, Ring ring, Axis axis, int corner,
                              Sprite sprite, float u, float v, int light) {
        float a = A[corner] * ring.r, b = B[corner] * ring.r;
        float x = ring.x + (axis == Axis.X ? 0 : axis == Axis.Y ? b : a);
        float y = ring.y + (axis == Axis.Y ? 0 : axis == Axis.Z ? b : a);
        float z = ring.z + (axis == Axis.Z ? 0 : axis == Axis.X ? b : a);
        out.pos(i, x / 16, y / 16, z / 16).color(i, -1).lightmap(i, light << 4)
                .uv(i, sprite.getFrameU(.001f + u * .998f / 16), sprite.getFrameV(.001f + v * .998f / 16));
    }

    private static void band(QuadEmitter out, Axis axis, Ring top, Ring bottom,
                             Sprite sprite, int v0, int v1, int light) {
        int step = top.r < 1 ? 2 : 1;
        for (int j = 0; j < 8; j += step) {
            int k = (j + step) & 7;
            int u = (j % 4) * 4;
            point(out, 0, top, axis, j, sprite, u, v0, light);
            point(out, 1, bottom, axis, j, sprite, u, v1, light);
            point(out, 2, bottom, axis, k, sprite, u + 4 * step, v1, light);
            point(out, 3, top, axis, k, sprite, u + 4 * step, v0, light);
            out.emit();
        }
    }

    private static void cap(QuadEmitter out, Ring ring, boolean up, Sprite sprite, int light) {
        for (int j = 1; j < 7; j += 2) {
            for (int i = 0; i < 4; i++) {
                int k = i == 0 ? 0 : j + i - 1;
                point(out, up ? i : 3 - i, ring, Axis.Y, k, sprite, 8 + A[k] * 7, 8 + B[k] * 7, light);
            }
            out.emit();
        }
    }
}
