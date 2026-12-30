package net.thenotfish.alkimicraft.client.model;

import java.util.function.Function;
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
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.Burial;
import net.thenotfish.alkimicraft.wonders.AshWonders;
import net.thenotfish.alkimicraft.wonders.VeinBlock;

/** Shape the connected veins of both wonders once during chunk meshing. */
public final class InvertedRootModel extends ForwardingBakedModel {
    private static final Direction[] FACES = Direction.values();
    private final Sprite skin, cut, sac, ash, soil, base, sand, stone;
    private final boolean channel;

    private InvertedRootModel(BakedModel original, Function<SpriteIdentifier, Sprite> atlas, boolean channel) {
        super(original);
        this.channel = channel;
        String tissue = channel ? "organ_channel" : "inverted_root";
        skin = atlas.apply(sprite(tissue));
        cut = atlas.apply(sprite(tissue + "_end"));
        sac = atlas.apply(sprite("inverted_sac"));
        ash = atlas.apply(sprite("bound_ash_top"));
        soil = atlas.apply(sprite(channel ? "organ_channel_soil" : "inverted_root_soil"));
        base = channel ? soil : atlas.apply(sprite("inverted_root_base"));
        sand = atlas.apply(new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, Identifier.of("minecraft", "block/sand")));
        stone = atlas.apply(new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, Identifier.of("minecraft", "block/stone")));
    }

    private static SpriteIdentifier sprite(String name) {
        return new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, AlkimiCraft.id("block/" + name));
    }

    public static void init() {
        var root = AlkimiCraft.id("inverted_root");
        var channel = AlkimiCraft.id("organ_channel");
        ModelLoadingPlugin.register(context -> context.modifyModelAfterBake().register((model, bake) -> {
            var id = bake.topLevelId();
            if (model == null || id == null || id.variant().equals(ModelIdentifier.INVENTORY_VARIANT)) return model;
            if (!id.id().equals(root) && !id.id().equals(channel)) return model;
            return new InvertedRootModel(model, bake.textureGetter(), id.id().equals(channel));
        }));
    }

    @Override public boolean isVanillaAdapter() { return false; }

    @Override public void emitBlockQuads(BlockRenderView view, BlockState state, BlockPos pos,
                                         Supplier<Random> random, RenderContext context) {
        var out = context.getEmitter();
        if (VeinBlock.embedded(view, pos, state)) {
            Burial material = Burial.of(state);
            Axis axis = state.get(VeinBlock.AXIS);
            long seed = state.getRenderingSeed(pos);
            boolean canCull = !context.hasTransform();
            for (var face : FACES) {
                if (canCull && context.isFaceCulled(face)) continue;
                // Buried and bare veins share a non-opaque block registration,
                // so vanilla's opaque-neighbour test can miss their interior faces.
                var neighbour = view.getBlockState(pos.offset(face));
                if (canCull && Burial.of(neighbour) != Burial.NONE) continue;
                boolean crown = face == Direction.UP && neighbour.isOf(channel ? AshWonders.ORGAN : AshWonders.TREE);
                surface(out, face, axis, material, crown, (int) (seed >> (5 * face.ordinal())));
            }
            return;
        }

        long seed = state.getRenderingSeed(pos);
        int links = VeinBlock.connections(view, pos, state);
        int roots = 0;
        for (var face : FACES) {
            if ((links & bit(face)) != 0 && view.getBlockState(pos.offset(face)).isOf(state.getBlock()))
                roots |= bit(face);
        }
        int path = Integer.bitCount(roots) > 1 ? roots : links;
        var from = primary(path, state.get(VeinBlock.AXIS));
        int rest = path & ~bit(from);
        var to = (rest == 0 || (rest & bit(from.getOpposite())) != 0)
                ? from.getOpposite() : FACES[Integer.numberOfTrailingZeros(rest)];
        boolean pendant = !channel && view.getBlockState(pos.down()).isAir()
                && (Integer.bitCount(links) == 1 || (seed & 7) < 3);
        float x = 7.3f + ((seed >> 4) & 7) * .2f;
        float y = pendant ? 9.3f : 7.3f + ((seed >> 7) & 7) * .2f;
        float z = 7.3f + ((seed >> 10) & 7) * .2f;
        float radius = (channel ? 2.95f : 3.55f) + ((seed >> 13) & 7) * .09f;
        // Sweep a continuous arc through a turn. Offshoots meet it under
        // the skin, with no extra cut faces at the back of the bend.
        boolean curved = from.getAxis() != to.getAxis();
        if (curved) {
            float r0 = width(view, state, pos, from, seed);
            float r1 = width(view, state, pos, to, seed);
            bend(out, from, to, r0, r1);
            x = 8 + 2 * (from.getOffsetX() + to.getOffsetX());
            y = 8 + 2 * (from.getOffsetY() + to.getOffsetY());
            z = 8 + 2 * (from.getOffsetZ() + to.getOffsetZ());
        }
        for (var face : FACES) {
            boolean main = face == from || face == to;
            boolean linked = (links & bit(face)) != 0;
            if (main ? curved : !linked) continue;
            var hub = new Ring(x, y, z, main ? radius : radius * .64f);
            boolean positive = face.getDirection() == Direction.AxisDirection.POSITIVE;
            float length = linked ? 8 : 3.85f;
            float r = linked ? width(view, state, pos, face, seed) : 1.6f;
            var rim = new Ring(8 + face.getOffsetX() * length, 8 + face.getOffsetY() * length,
                    8 + face.getOffsetZ() * length, r);
            if (positive) band(out, face.getAxis(), rim, hub, skin, 0, 8, 0);
            else band(out, face.getAxis(), hub, rim, skin, 8, 16, 0);
            if (!linked || (roots == 0 && view.getBlockState(pos.offset(face)).isAir()))
                cap(out, face.getAxis(), rim, positive, cut, 0);
        }
        if (pendant) curtain(out, x, y, z, seed);
    }

    private void surface(QuadEmitter out, Direction face, Axis axis, Burial material, boolean crown, int seed) {
        Sprite host = material == Burial.SAND ? sand : material == Burial.STONE ? stone : ash;
        boolean end = face.getAxis() == axis;
        // The vertical axis in face coordinates is Z on a floor or ceiling.
        boolean across = end ? (seed & 1) == 0 : axis != (face.getAxis() == Axis.Y ? Axis.Z : Axis.Y);
        int turn = across ? MutableQuadView.BAKE_ROTATE_90 : 0;
        if (crown || host == ash) {
            // Ash has hand-drawn traces. Keep the surface intact under the seed
            // and vary the orientation of the forks where the sides are exposed.
            Sprite layer = crown ? host : end && face != Direction.UP ? base : soil;
            if ((seed & 2) != 0) turn |= MutableQuadView.BAKE_FLIP_U;
            if ((seed & 4) != 0 && (end || axis != Axis.Y)) turn |= MutableQuadView.BAKE_FLIP_V;
            out.square(face, 0, 0, 1, 1, 0).spriteBake(layer, MutableQuadView.BAKE_LOCK_UV | (crown ? 0 : turn))
                    .color(-1, -1, -1, -1).emit();
            return;
        }

        // In sand and rock, partition the host face around a hairline of tissue.
        // Every piece shares its plane and UV scale. No decal fights the surface.
        int centre = 6 + ((seed >>> 1) & 3);
        int first = 1 + ((seed >>> 3) & 3), last = 15 - ((seed >>> 5) & 3);
        boolean slant = (seed & 128) != 0;
        patch(out, face, across, host, 0, 0, 16, first, 0);
        patch(out, face, across, host, 0, last, 16, 16, 0);
        for (int i = 0; i < 3; i++) {
            int bottom = i == 0 ? first : i == 1 ? 6 : 10;
            int top = i == 0 ? 6 : i == 1 ? 10 : last;
            int left = centre + (i == 1 ? -1 : slant == (i == 0) ? -2 : 1);
            int right = left + (i == 1 ? 3 : 1 + ((seed >>> (8 + i)) & 1));
            patch(out, face, across, host, 0, bottom, left, top, 0);
            patch(out, face, across, skin, left, bottom, right, top, turn);
            patch(out, face, across, host, right, bottom, 16, top, 0);
        }
    }

    private static void patch(QuadEmitter out, Direction face, boolean across, Sprite sprite,
                              int left, int bottom, int right, int top, int turn) {
        if (across) out.square(face, bottom / 16f, left / 16f, top / 16f, right / 16f, 0);
        else out.square(face, left / 16f, bottom / 16f, right / 16f, top / 16f, 0);
        out.spriteBake(sprite, MutableQuadView.BAKE_LOCK_UV | turn).color(-1, -1, -1, -1).emit();
    }

    private static int bit(Direction face) { return 1 << face.ordinal(); }

    private static Direction primary(int mask, Axis preferred) {
        Direction first = FACES[Integer.numberOfTrailingZeros(mask)];
        int best = 0;
        for (Direction face : FACES) {
            if ((mask & bit(face)) == 0) continue;
            int score = (mask & bit(face.getOpposite())) == 0 ? 1 : 3;
            if (face.getAxis() == preferred) score++;
            if (score > best) {
                best = score;
                first = face;
            }
        }
        return first;
    }

    private float width(BlockRenderView view, BlockState state, BlockPos pos, Direction face, long seed) {
        var other = pos.offset(face);
        var next = view.getBlockState(other);
        if (!next.isOf(state.getBlock())) return next.isAir() ? 2.5f : 1.85f;
        if (Burial.of(next) != Burial.NONE) return 2.35f;
        // Both halves use the seed on the negative side of the shared face.
        long joint = face.getDirection() == Direction.AxisDirection.POSITIVE ? seed : state.getRenderingSeed(other);
        return (channel ? 2.45f : 3.15f) + ((joint >> (16 + 3 * face.getAxis().ordinal())) & 7) * .12f;
    }

    // The centre follows a quadratic Bezier through the block. At each end
    // the octagon lies exactly in the face, matching a straight segment.
    private void bend(QuadEmitter out, Direction from, Direction to, float start, float finish) {
        Vec3i normal = from.getVector().crossProduct(to.getVector());
        // Three spans suffice for the quarter turn. The midline is about 13 pixels long.
        for (int i = 0; i < 3; i++) {
            for (int j = 0; j < 8; j++) {
                for (int v = 0; v < 4; v++) {
                    int k = (j + v / 2) & 7;
                    float t = (i + (v == 1 || v == 2 ? 1 : 0)) / 3f;
                    float s = 1 - t;
                    float r = s * start + t * finish;
                    float a = A[k] * r / (float) Math.sqrt(s * s + t * t);
                    float b = B[k] * r;
                    float p = 8 * s * s + t * a, q = 8 * t * t + s * a;
                    vertex(out, v, 8 + p * from.getOffsetX() + q * to.getOffsetX() + b * normal.getX(),
                            8 + p * from.getOffsetY() + q * to.getOffsetY() + b * normal.getY(),
                            8 + p * from.getOffsetZ() + q * to.getOffsetZ() + b * normal.getZ(),
                            skin, 8 + (j % 4 + v / 2 - 2) * .83f * r, 1.5f + t * 13, 0);
                }
                out.emit();
            }
        }
    }

    // The translucent-looking fringe and filaments fit in the empty cell below.
    private void curtain(QuadEmitter out, float x, float y, float z, long seed) {
        float r = 3.7f + ((seed >> 23) & 7) * .40f;
        float low = .5f - ((seed >> 19) & 7) * .91f;
        float drift = (seed & 8) == 0 ? -.75f : .75f;
        var neck = new Ring(x, y - 1.75f, z, 1.95f);
        var upper = new Ring(x + drift * .5f, 4.8f, z, r * .68f);
        var dome = new Ring(x + drift, 2.7f + low * .45f, z, r);
        var lip = new Ring(x + drift, low, z, r * .73f);
        band(out, Axis.Y, neck, upper, sac, 0, 4, 6);
        band(out, Axis.Y, upper, dome, sac, 4, 8, 13);
        band(out, Axis.Y, dome, lip, sac, 8, 15, 15);
        cap(out, Axis.Y, lip, false, sac, 15);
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
        vertex(out, i, x, y, z, sprite, u, v, light);
    }

    private static void vertex(QuadEmitter out, int i, float x, float y, float z, Sprite sprite,
                               float u, float v, int light) {
        out.pos(i, x / 16, y / 16, z / 16).color(i, -1).lightmap(i, light << 4)
                .uv(i, sprite.getFrameU(.001f + u * .998f / 16), sprite.getFrameV(.001f + v * .998f / 16));
    }

    private static void band(QuadEmitter out, Axis axis, Ring top, Ring bottom,
                             Sprite sprite, int v0, int v1, int light) {
        int step = top.r < 1 ? 2 : 1;
        // Measure along the taper, including the drift of fine hanging threads.
        float x = top.x - bottom.x, y = top.y - bottom.y, z = top.z - bottom.z, dr = top.r - bottom.r;
        float length = (float) Math.sqrt(x*x + y*y + z*z + dr*dr);
        float mid = Math.clamp((v0 + v1) * .5f, length * .5f, 16 - length * .5f);
        float start = mid - Math.copySign(length * .5f, v1 - v0);
        float end = 2 * mid - start;
        // Chord widths on the eight- and four-sided rings. Repeat before exceeding the sprite.
        float chord = step == 1 ? .83f : 1.535f;
        int repeat = chord * Math.max(top.r, bottom.r) > 4 ? 2 : 4;
        for (int j = 0; j < 8; j += step) {
            int k = (j + step) & 7;
            int u = j / step % repeat - repeat / 2;
            point(out, 0, top, axis, j, sprite, 8 + u * chord * top.r, start, light);
            point(out, 1, bottom, axis, j, sprite, 8 + u * chord * bottom.r, end, light);
            point(out, 2, bottom, axis, k, sprite, 8 + (u+1) * chord * bottom.r, end, light);
            point(out, 3, top, axis, k, sprite, 8 + (u+1) * chord * top.r, start, light);
            out.emit();
        }
    }

    private static void cap(QuadEmitter out, Axis axis, Ring ring, boolean positive, Sprite sprite, int light) {
        for (int j = 1; j < 7; j += 2) {
            for (int i = 0; i < 4; i++) {
                int k = i == 0 ? 0 : j + i - 1;
                point(out, positive ? i : 3 - i, ring, axis, k, sprite, 8 + A[k] * ring.r, 8 + B[k] * ring.r, light);
            }
            out.emit();
        }
    }
}
