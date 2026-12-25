package net.thenotfish.alkimicraft.weather;

import net.minecraft.util.math.MathHelper;

/** Simple game model of surface heat, canopy shelter and water carried by the air.
 * All quantities except temperature (game degrees C) use continuous, normalized units.
 * Cover and ground are response curves, not quotas or unlock conditions. */
public record SurfaceClimate(float ground, float cover, float vapor, float heat, float rain) {
    public static final SurfaceClimate ASH = new SurfaceClimate(0, 0, 0, 0, 0);

    public static float baseline(long dayTime, int y) {
        double sun = Math.sin(Math.floorMod(dayTime, 24000L) * (2 * Math.PI / 24000));
        return 40 + (float) (sun * 8) - MathHelper.clamp((y - 64) * .06f, -4, 9);
    }

    private static float capacity(float temperature) {
        return .62f * (float) Math.exp((temperature - 22) / 29);
    }

    public float temperature(long dayTime, int y) {
        return baseline(dayTime, y) + heat;
    }

    public float humidity(long dayTime, int y) {
        return Math.min(1, (.052f + vapor) / capacity(temperature(dayTime, y)));
    }

    float surplus(float ambient, float front) {
        return vapor + .052f - capacity(ambient + heat - 7 * front);
    }

    private static float shade(float density, float area) {
        return (float) -Math.expm1(-area * density);
    }

    // One step is five seconds of loaded game time. Vegetation catches drifting
    // moisture. Ash holds heat, while exposed sand, foliage and water cool the air.
    public SurfaceClimate evolve(float sand, float leaves, float water, float hotRock, float wind,
                                 float ambient, float front, float storm) {
        return evolve(sand, leaves, water, hotRock, wind, ambient, front, storm, 1f);
    }

    SurfaceClimate evolve(float sand, float leaves, float water, float hotRock, float wind,
                          float ambient, float front, float storm, float regional) {
        float g = MathHelper.lerp(.12f, ground, shade(sand, 4));
        float c = MathHelper.lerp(.095f, cover, shade(leaves, 16));
        float wet = shade(water, 18);
        float breeze = wind * (1 - .5f * c);
        float equilibrium = 6 * hotRock - 9 * g - 10 * c - 5 * wet;
        float h = MathHelper.lerp(.075f, heat, equilibrium);
        float moisture = (.19f * g + .89f * c + .35f * wet) * (1 - .48f * breeze);
        float v = Math.max(0, MathHelper.lerp(.055f, vapor, moisture) - .029f * rain);
        // A passing front cools rising air. Only the condensed excess can fall.
        // Loss of vapor feeds back into the shower, even if the land stays unchanged.
        float excess = Math.max(0, v + .052f - capacity(ambient + h - 7 * front));
        float shower = shade(excess, 5) * (1 - storm);
        float intensity = MathHelper.lerp(.19f, rain, shower * regional);
        if (intensity < .0001f) intensity = 0;
        if (g + c + v + Math.abs(h) + intensity < .0001f) return ASH;
        return new SurfaceClimate(g, c, v, h, intensity);
    }
}
