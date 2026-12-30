package net.thenotfish.alkimicraft.client.model;

import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.model.loading.v1.ModelLoadingPlugin;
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
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.BlockRenderView;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.wonders.AshWonders;
import net.thenotfish.alkimicraft.wonders.WindFold;

/** A single swept membrane, shaped once when the chunk mesh is built. */
public final class WindFoldModel extends ForwardingBakedModel {
    private final Sprite stem, bell, bore;

    private WindFoldModel(BakedModel model, Function<SpriteIdentifier, Sprite> atlas) {
        super(model);
        stem = atlas.apply(sprite("organ_flute"));
        bell = atlas.apply(sprite("organ_bell"));
        bore = atlas.apply(sprite("organ_bore"));
    }

    private static SpriteIdentifier sprite(String name) {
        return new SpriteIdentifier(PlayerScreenHandler.BLOCK_ATLAS_TEXTURE, AlkimiCraft.id("block/" + name));
    }

    public static void init() {
        var pipe = AlkimiCraft.id("organ_pipe");
        ModelLoadingPlugin.register(context -> context.modifyModelAfterBake().register((model, bake) -> {
            var key = bake.topLevelId();
            if (model == null || key == null || !key.id().equals(pipe)
                    || key.variant().equals(ModelIdentifier.INVENTORY_VARIANT)) return model;
            return new WindFoldModel(model, bake.textureGetter());
        }));
    }

    // Use the same samples on both sides of a joint, even across chunk sections.
    private record Joint(float x, float z, float scale) {
        static Joint at(long seed, int y) {
            double phase = (seed & 1023) * .00614 + y * (.65 + ((seed >> 10) & 15) * .017);
            return new Joint((float) Math.sin(phase) * .22f, (float) Math.cos(phase * .83) * .12f,
                    .79f + .21f * (float) Math.cos(phase * 1.38));
        }
    }

    @Override public boolean isVanillaAdapter() { return false; }

    @Override public void emitBlockQuads(BlockRenderView view, BlockState state, BlockPos pos,
                                         Supplier<Random> random, RenderContext context) {
        long seed = state.getRenderingSeed(pos.withY(0));
        boolean foot = !view.getBlockState(pos.down()).isOf(AshWonders.PIPE);
        Joint bottom = foot ? new Joint(0, 0, 1.24f) : Joint.at(seed, pos.getY());
        Joint top = Joint.at(seed, pos.getY() + 1);
        boolean tip = state.get(AshWonders.TIP);
        float radius = switch (state.get(AshWonders.THICKNESS)) {
            case 1 -> 3 / 16f;
            case 2 -> 5 / 16f;
            default -> 6 / 16f;
        };
        float angle = WindFold.angle(pos, seed);
        float sin = MathHelper.sin(angle), cos = MathHelper.cos(angle);
        float reach = .25f + ((seed >> 24) & 15) * .023f;
        float height = tip ? WindFold.tipHeight(seed) : 1;
        float opening = .57f + ((seed >> 4) & 7) * .041f;
        float spread = 1.65f + ((seed >> 12) & 15) * .089f;
        float shoulder = .6f + ((seed >> 20) & 7) * .16f;
        context.pushTransform(quad -> {
            var axis = quad.lightFace().getAxis();
            boolean edge = axis == Direction.Axis.X;
            boolean slit = tip && edge && Math.abs(quad.x(0) - .5f) < radius * .3f;
            Sprite sprite = slit ? bore : tip ? bell : stem;
            for (int i = 0; i < 4; i++) {
                float x = (quad.x(i) - .5f) / radius, y = quad.y(i), z = quad.z(i) - .5f;
                float width = MathHelper.lerp(y, bottom.scale, top.scale);
                float dx = MathHelper.lerp(y, bottom.x, top.x);
                float dz = MathHelper.lerp(y, bottom.z, top.z);
                // The two inner strips in art/wonders.mjs meet at both ends of the slit.
                if (tip) {
                    if (Math.abs(x) < .3f) x = Math.signum(x) * Math.max(0, spread * y * (.75f - y));
                    width *= 1 - .95f * y * y + shoulder * y * (1 - y);
                    dx += reach * y * y;
                    // Stretch the opening and compress the solid tip by the same amount.
                    y = y <= .75f ? opening * y / .75f : MathHelper.lerp((y - .75f) * 4, opening, 1);
                }
                // One rounded ridge on each side, thinning out at the exposed edges.
                float depth = Math.abs(x) > .8f ? .21f : Math.abs(x) > .4f ? 1 : .54f;
                float across = width * x * radius;
                float through = width * depth * z;
                // Project the folded width onto the sprite before applying the sway.
                // The same local point on two strips samples the same texel.
                float u = edge ? (slit ? .25f : .5f + Math.signum(x) * radius) + through : .5f + across;
                float v = axis == Direction.Axis.Y ? .5f + through : 1 - y * height;
                quad.uv(i, sprite.getFrameU(MathHelper.clamp(u, .001f, .999f)),
                        sprite.getFrameV(MathHelper.clamp(v, .001f, .999f)));
                dx += across;
                dz += through + width * .07f * x * x;
                quad.pos(i, .5f + dx * cos - dz * sin, y * height, .5f + dz * cos + dx * sin);
                int shade = 255 - (int) (seed & 31);
                if (foot) shade = Math.round(MathHelper.lerp(y, 127, shade));
                quad.color(i, 0xff000000 | shade * 0x010101);
            }
            return true;
        });
        try {
            super.emitBlockQuads(view, state, pos, random, context);
        } finally {
            context.popTransform();
        }
    }
}
