package net.thenotfish.alkimicraft.wonders;

import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/** Shared geometry and porosity for the wind organ, in the world and on the client. */
public final class WindFold {
    private WindFold() {}

    public static boolean matches(BlockState state) {
        return state.isOf(AshWonders.PIPE) || state.isOf(AshWonders.ORGAN);
    }

    // One heading for the whole column. Local X follows the broad face.
    public static float angle(BlockPos pos, long seed) {
        return .4f * MathHelper.sin(pos.getX() * .13f + pos.getZ() * .17f)
                + ((seed >> 16) & 255) * .007f - .89f;
    }

    public static float tipHeight(long seed) {
        return .79f + ((seed >> 28) & 15) * .014f;
    }

    public static float height(BlockState state, BlockPos pos) {
        if (state.isOf(AshWonders.ORGAN)) return (1 + state.get(Properties.AGE_3)) * .25f;
        return state.get(AshWonders.TIP) ? tipHeight(state.getRenderingSeed(pos.withY(0))) : 1;
    }

    /** Fraction passing through a single fold on one upwind ray. */
    public static float transmission(BlockState state, BlockPos pos, int distance, double dx, double dz) {
        if (state.isOf(AshWonders.ORGAN)) {
            // The low crown shelters seedlings before the surrounding folds emerge.
            return 1 - .08f * (1 + state.get(Properties.AGE_3)) * Math.max(0, 4 - distance) / 3;
        }
        if (distance > 6) return 1;
        float angle = angle(pos, state.getRenderingSeed(pos.withY(0)));
        float normal = (float) Math.abs(dz * MathHelper.cos(angle) - dx * MathHelper.sin(angle));
        float width = .17f + .15f * state.get(AshWonders.THICKNESS);
        float coverage = width * (.52f + .48f * normal) * (state.get(AshWonders.TIP) ? .72f : 1);
        return 1 - coverage * (7 - distance) / 6;
    }

    /** A stand can slow more air than a single fold, but wind still leaks through it. */
    public static float combine(float current, float through) {
        return Math.max(.22f, current * through);
    }
}
