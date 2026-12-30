package net.thenotfish.alkimicraft.client.gui;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.state.property.Property;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.thenotfish.alkimicraft.blocks.DustNet;
import net.thenotfish.alkimicraft.blocks.LeveledBarrel;
import net.thenotfish.alkimicraft.blocks.PressBlock;
import net.thenotfish.alkimicraft.blocks.Sieve;
import net.thenotfish.alkimicraft.glass.GlassKiln;
import net.thenotfish.alkimicraft.glass.StoneAnvil;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;

import static net.minecraft.state.property.Properties.*;
import static net.thenotfish.alkimicraft.client.gui.WorkshopStep.*;
import static net.thenotfish.alkimicraft.glass.Glassworks.*;

/** A model study in book space. No block entities, world edits or player stacks. */
final class WorkshopModel {
    private static final int LIGHT = LightmapTextureManager.MAX_LIGHT_COORDINATE;
    private static final int OVERLAY = OverlayTexture.DEFAULT_UV;
    private final MinecraftClient client = MinecraftClient.getInstance();
    private final DrawContext g;
    private final MatrixStack m;
    private final WorkshopStep step;
    private final float time, spread;
    private Block[] courses;
    private int layers;

    WorkshopModel(DrawContext g, WorkshopStep step, float time, float spread) {
        this.g = g;
        this.m = g.getMatrices();
        this.step = step;
        this.time = time;
        this.spread = spread;
    }

    static boolean layered(WorkshopStep step) {
        return switch (step) {
            case BED, ANVIL, HAMMER, STRIKE, BUBBLE, CLAY, FILL, BATCH, FLUX, SIEVE -> false;
            default -> true;
        };
    }

    static float elevation(WorkshopStep step) {
        return switch (step) {
            case BED, WALL, ROOF -> 42;
            case BUBBLE -> 10;
            case PLAN, COOL, MELT, GATHER, FIRE, HEAT, CERAMIC, BEND -> 19;
            default -> 26;
        };
    }

    void draw(int x, int y, int width, int height, float yaw, float pitch) {
        g.enableScissor(x, y, x + width, y + height);
        m.push();
        try {
            boolean diagram = layered(step) && switch (step) {
                case STAND, NET, SHAKE, CATCH, BATH, ALIGN, WATER, DISH, BOIL, CRYSTALS -> false;
                default -> true;
            };
            if (diagram && spread > .8f) courses = new Block[27];
            m.translate(x + width * .5f + (diagram ? spread * 14 : 0), y + height * .52f, 155);
            float size = Math.min(1, width / 158f);
            m.scale(size, -size, size);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(pitch));
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(yaw));
            switch (step) {
                case SIEVE, STAND, NET, SHAKE, CATCH -> wind();
                case CLAY -> clay();
                case ANVIL, HAMMER, STRIKE -> forge();
                case BUBBLE -> blow();
                case BATH, ALIGN, WATER -> still();
                case FILL -> press();
                case DISH, BOIL, CRYSTALS -> dish();
                case BATCH, FLUX -> campfire();
                default -> kiln();
            }
            // Draw with depth testing before DrawContext resumes its flat GUI batch.
            g.getVertexConsumers().draw();
            if (courses != null) {
                m.loadIdentity();
                m.translate(0, 0, 260);
                plans(x + 10, y + height / 2);
            }
        } finally {
            m.pop();
            g.disableScissor();
        }
    }

    private void frame(float scale, float height) {
        m.scale(scale, scale, scale);
        m.translate(0, -height, 0);
    }

    // The plans always face the reader, even when the model turns. Empty squares stay open.
    private void plans(int x, int cy) {
        for (int layer = 0; layer < layers; layer++) {
            int y = cy + (layers - 1 - 2 * layer) * 23 - 11;
            g.fill(x - 3, y - 3, x + 26, y + 26, 0xff132628);
            g.drawBorder(x - 3, y - 3, 29, 29, 0xffb99157);
            for (int i = 0; i < 9; i++) {
                Block b = courses[layer * 9 + i];
                int l = x + (i % 3) * 8, t = y + (i / 3) * 8;
                if (b == null) {
                    g.fill(l + 3, t + 3, l + 4, t + 4, 0xff57867d);
                    continue;
                }
                int ink = b == Blocks.COBBLESTONE ? 0xffa0a49e : b == KILN_BRICKS ? 0xffba6c45 :
                        b == ANNEALING_CHAMBER ? 0xff76c5b4 : 0xfff7bd5b;
                g.fill(l, t, l + 7, t + 7, ink);
                g.fill(l, t, l + 7, t + 1, 0x63fffadb);
                if (b == GLASS_KILN || b == ANNEALING_CHAMBER)
                    g.fill(l + 2, t + 3, l + 5, t + 7, 0xff402a1e);
                if (b == KILN_CROWN) g.fill(l + 2, t + 2, l + 5, t + 5, 0xff402a1e);
            }
        }
    }

    private void masonry(BlockState state, int x, int layer, int z, float y) {
        if (courses != null) {
            courses[layer * 9 + (z + 1) * 3 + x + 1] = state.getBlock();
            layers = Math.max(layers, layer + 1);
        }
        block(state, x, y, z);
    }

    // Project a particle into GUI pixels, retaining its depth in the miniature.
    private void fleck(float x, float y, float z, int size, int color) {
        var pt = m.peek().getPositionMatrix().transformPosition(x, y, z, new org.joml.Vector3f());
        m.push();
        m.loadIdentity();
        m.translate(Math.round(pt.x), Math.round(pt.y), pt.z);
        g.fill(0, 0, size, size, color);
        m.pop();
    }

    // Local coordinates specify the centre of the footprint and the bottom face.
    private void block(BlockState state, float x, float y, float z) {
        m.push();
        m.translate(x - .5f, y, z - .5f);
        client.getBlockRenderManager().renderBlockAsEntity(state, m, g.getVertexConsumers(), LIGHT, OVERLAY);
        m.pop();
    }

    private void tool(ItemStack stack, float x, float y, float z, float size, float angle) {
        m.push();
        m.translate(x, y, z);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(angle));
        m.scale(size, size, size);
        client.getItemRenderer().renderItem(stack, ModelTransformationMode.NONE, LIGHT, OVERLAY, m,
                g.getVertexConsumers(), client.world, 0);
        m.pop();
    }

    private float ease(float from, float to) {
        float t = MathHelper.clamp((time - from) / (to - from), 0, 1);
        return t * t * (3 - 2 * t);
    }

    private float lift(float start) {
        return .72f * (1 - ease(start, start + .18f));
    }

    // Read the same named properties as the resource pack, including private kiln profiles.
    private static <T extends Comparable<T>> BlockState variant(Block block, Property<T> property, String value) {
        return block.getDefaultState().with(property, property.parse(value).orElseThrow());
    }

    private static BlockState stage(Block block, int value) {
        return variant(block, block.getStateManager().getProperty("stage"), Integer.toString(value));
    }

    private void kiln() {
        boolean roof = step != BED && step != WALL && step != MOUTH && step != CHAMBER;
        float gap = spread * 1.72f;
        if (step == PLAN) gap += (1 - spread) * (1 - ease(.08f, .55f)) * 1.05f;
        float wall = 1 + gap;
        float top = wall * 2;
        frame(step == BED ? 32 : (roof ? 27 : 30) / (1 + gap * .35f),
                step == BED ? .5f : roof ? top * .5f + .32f : wall * .5f + .5f);
        int heat = switch (step) {
            case PLAN -> 4;
            case FIRE -> time < .18f ? 1 : time < .46f ? 2 : 3;
            case MELT -> time < .43f ? 3 : 4;
            case GATHER -> time < .43f ? 4 : 3;
            case ROOF, MOUTH, WALL, CHAMBER, BED -> 0;
            default -> 3;
        };
        for (int z = -1; z <= 1; ++z) for (int x = -1; x <= 1; ++x) {
            float delay = ((z + 1) * 3 + x + 1) * .055f;
            if (step == BED && time < delay) continue;
            masonry(Blocks.COBBLESTONE.getDefaultState(), x, 0, z, step == BED ? lift(delay) : 0);
            if (step == BED || x == 0 && z == 0) continue;
            BlockState state = KILN_BRICKS.getDefaultState();
            float offset = 0;
            if (z == 1 && x <= 0) {
                if (step == WALL || x == -1 && step == MOUTH) continue;
                if (x == 0) {
                    state = GLASS_KILN.getDefaultState().with(GlassKiln.STAGE, heat);
                    if (step == MOUTH) offset = lift(.14f);
                } else {
                    int load = step == COOL ? (time < .2f ? 0 : time < .63f ? 3 : 4) : 0;
                    state = ANNEALING_CHAMBER.getDefaultState().with(GlassKiln.STAGE, load);
                    if (step == CHAMBER) offset = lift(.14f);
                }
                state = state.with(HORIZONTAL_FACING, Direction.SOUTH);
            } else if (step == WALL) {
                if (time < delay) continue;
                offset = lift(delay);
            }
            masonry(state, x, 1, z, wall + offset);
        }
        if (!roof) return;
        boolean capped = step != ROOF || time >= .55f;
        int i = 0;
        for (Direction side : Direction.Type.HORIZONTAL) {
            float start = i++ * .085f;
            if (step == ROOF && time < start) continue;
            var shoulder = capped ? variant(KILN_BRICKS, KILN_BRICKS.getStateManager().getProperty("shape"),
                    side.asString()) : KILN_BRICKS.getDefaultState();
            masonry(shoulder, side.getOffsetX(), 2, side.getOffsetZ(), top + (step == ROOF ? lift(start) : 0));
        }
        if (capped) masonry(KILN_CROWN.getDefaultState(), 0, 2, 0, top + (step == ROOF ? lift(.55f) : 0));
        // Tools approach from outside the south wall, then withdraw with the workpiece.
        float reach = ease(.04f, .33f) - ease(.48f, .78f);
        if (step == GATHER || step == COOL && time < .24f) {
            var stack = step == COOL ? COOL.samples[0] : GATHER.samples[time < .43f ? 0 : 1];
            float z = step == COOL ? 2.55f - ease(0, .23f) : 2.42f - reach * .79f;
            m.push();
            m.translate(step == COOL ? -1 : 0, wall + .48f, z);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-89));
            tool(stack, 0, 0, 0, 1.15f, 0);
            m.pop();
        } else if (step == CERAMIC || step == HEAT || step == BEND || step == FIRE || step == MELT) {
            var stack = switch (step) {
                case CERAMIC -> new ItemStack(time < .45f ? UNFIRED_BLOWPIPE : CLAY_BLOWPIPE);
                case FIRE -> FIRE.samples[time < .25f ? 0 : 1];
                default -> step.samples[time < .45f ? 0 : 2];
            };
            if ((step != FIRE || time < .6f) && (step != MELT || time < .43f))
                tool(stack, .2f, wall + .55f, 2.25f - reach, .88f, -35);
        }
        if (heat >= 3) for (int n = 0; n < 8; n++) {
            float t = (n * .37f + time * (5 + n % 4)) % 1;
            fleck(.15f * MathHelper.sin(n + 4 * t) + .25f * t, top + 1 + t * .75f, 0,
                    n % 2 + 1, t < .35f ? 0xfff5ad5b : 0x90b3bba2);
        }
    }

    private void forge() {
        frame(61, .78f);
        float beat = MathHelper.clamp((time - .08f) * 4.5f, 0, 3);
        int hits = Math.min(3, (int) (beat + .3f));
        int stage = step == STRIKE ? 1 + hits : 0;
        block(STONE_ANVIL.getDefaultState().with(StoneAnvil.STAGE, stage), 0, 0, 0);
        if (step == ANVIL) return;
        if (step == STRIKE && beat == 3) return;
        // Rotate around the grip so the head meets the billet at the bottom of each stroke.
        float phase = beat % 1;
        float swing = step == HAMMER ? .15f : phase < .7f ? phase * phase / .49f :
                (float) Math.pow((1 - phase) / .3f, 2);
        m.push();
        m.translate(.9, 1.16, 0);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(40 + swing * 51));
        tool(STRIKE.samples[1], 0, .52f, 0, 1.12f, 0);
        m.pop();
        if (step == STRIKE && phase >= .7f) {
            float t = (phase - .7f) / .3f;
            for (int i = 0; i < 9; i++) {
                float a = i * 2.4f;
                fleck(.72f * t * MathHelper.cos(a), .87f + (.65f + i * .04f) * t - .84f * t * t,
                        .6f * t * MathHelper.sin(a), t > .55f ? 1 : 2, i % 3 == 0 ? 0xffff943c : 0xffffda76);
            }
        }
    }

    private void blow() {
        frame(84, 0);
        int phase = time < .28f ? 0 : time < .59f ? 1 : 2;
        float turn = time * 540;
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(-46 + 4 * MathHelper.sin(time * 12)));
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(turn));
        tool(BUBBLE.samples[phase], 0, -.19f, 0, 1, 0);
    }

    private void wind() {
        if (step == SIEVE) {
            frame(86, .25f);
            block(BlockInit.SIEVE.getDefaultState().with(Sieve.STAGE, (int) (ease(.1f, .6f) * Sieve.BATCH)), 0, 0, 0);
            return;
        }
        float gap = spread * .75f;
        float x = step == STAND ? 0 : -.5f;
        frame((step == STAND ? 64 : 56) / (1 + gap * .4f), .66f + gap * .5f);
        block(BlockInit.WINNOWER.getDefaultState().with(HORIZONTAL_AXIS, Direction.Axis.X), x, 0, 0);
        boolean caught = step == CATCH && time > .55f || step == SHAKE && time > .74f;
        int load = switch (step) {
            case SHAKE -> time < .14f ? Sieve.BATCH : time < .50f ? Sieve.FALLING + (int) ((time - .14f) / .12f)
                    : time < .65f ? Sieve.COARSE : Sieve.READY;
            case CATCH -> Sieve.READY;
            default -> 0;
        };
        float shake = step == SHAKE && time < .65f ? .065f * MathHelper.sin(time * 56) : 0;
        block(BlockInit.SIEVE.getDefaultState().with(Sieve.STAGE, caught ? Sieve.WINNOWED : load),
                x + shake, 1 + gap + (step == STAND ? lift(.12f) : 0), 0);
        if (step == STAND) return;
        block(BlockInit.DUST_NET.getDefaultState().with(DustNet.LINED, step != NET || time >= .5f)
                .with(DustNet.DUST, caught ? 1 : 0), .5f, step == NET ? lift(.04f) : 0, 0);
        if (step == CATCH && !caught)
            tool(ItemInit.FINE_EARTH.getDefaultStack(), ease(.04f, .55f) - .5f, .64f, 0, .32f, 0);
    }

    private void clay() {
        frame(66, .69f);
        block(BlockInit.WOODEN_BARREL_WATER.getDefaultState().with(LeveledBarrel.LEVEL, time < .6f ? 3 : 2), 0, 0, 0);
        if (time < .6f) {
            for (int i = 0; i < 4; i++)
                tool(CLAY.samples[0], (i % 2 - .5f) * .48f, .64f + lift(i * .12f), (i / 2 - .5f) * .4f, .4f, 0);
        } else tool(CLAY.samples[2], 0, 1.2f, 0, .58f, 0);
    }

    private void press() {
        frame(73, .54f);
        block(BlockInit.PRESS.getDefaultState().with(PressBlock.VESSEL, 1)
                .with(PressBlock.LOADED, time < .65f && time % .2f < .1f)
                .with(PressBlock.FILL, (int) (ease(0, .65f) * 3)), 0, 0, 0);
    }

    private void still() {
        float gap = spread * .68f;
        frame(55 / (1 + gap * .32f), .91f + gap * .5f);
        boolean filled = step == WATER && time >= .62f;
        block(SAND_BATH.getDefaultState().with(LIT, step == WATER || step == BATH && time > .3f), -.5f, 0, 0);
        block((filled ? DISTILLED_FLASK : ROUND_FLASK).getDefaultState(), .5f, step == BATH ? lift(.22f) : 0, 0);
        if (step == BATH && time < .48f) return;
        var direction = step == ALIGN && time < .36f ? Direction.NORTH : Direction.EAST;
        block(stage(RETORT, step == WATER && !filled ? 2 : 0).with(HORIZONTAL_FACING, direction),
                -.5f, 1 + gap + (step == BATH ? lift(.48f) : 0), 0);
        if (step == WATER && !filled) {
            float fall = (time * 6) % 1;
            float x = .04f + .46f * fall, y = 1.48f + gap - fall * fall * (.65f + gap);
            fleck(x, y, 0, 3, 0xff69c9d9);
            fleck(x, y + .023f, 0, 1, 0xffd4ffff);
        }
    }

    private void dish() {
        float gap = spread * .65f;
        frame(62 / (1 + gap * .45f), .7f + gap * .5f);
        block(SAND_BATH.getDefaultState().with(LIT, true), 0, 0, 0);
        int stage = switch (step) {
            case BOIL -> time < .22f ? 0 : time < .56f ? 1 : 2;
            case CRYSTALS -> time < .52f ? 2 : 3;
            default -> 0;
        };
        block(stage(EVAPORATING_DISH, stage), 0, 1 + gap + (step == DISH ? lift(.12f) : 0), 0);
        if (step == BOIL && stage < 2)
            tool(BOIL.samples[stage], 0, 1.55f + gap, 0, .54f, stage == 1 ? 145 : 0);
        if (stage == 2) for (int i = 0; i < 12; i++) {
            float t = (time * 5 + i * .29f) % 1;
            fleck((i % 3 - 1) * .15f + .04f * MathHelper.sin(t * 9 + i), 1.2f + gap + .68f * t,
                    0, 1 + (int) (t * 3), t > .7f ? 0x50fffce4 : 0xbbfffce4);
        }
    }

    private void campfire() {
        frame(82, .43f);
        block(BlockInit.TIPI_FIRE.getDefaultState().with(LIT, true), 0, 0, 0);
        var input = step == BATCH ? Items.STICK : GLASSWORT_SPRIG;
        var output = step == BATCH ? ItemInit.PLANT_ASH : SODA_ASH;
        tool(new ItemStack(time < .5f ? input : output), 0, .72f + .08f * MathHelper.cos(time * 8), 0, .57f, 0);
        for (int i = 0; i < 10; i++) {
            float t = (time * 7 + i * .31f) % 1;
            fleck(MathHelper.cos(i * 4) * .3f, .25f + .6f * t, .18f, 1 + i % 2, 0xffffb657);
        }
    }
}
