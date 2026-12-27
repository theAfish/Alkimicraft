package net.thenotfish.alkimicraft.weather;

import net.minecraft.util.math.MathHelper;

/** Simple game model of surface heat, canopy shelter and water carried by the air.
 * All quantities except temperature (game degrees C) use continuous, normalized units.
 * Cover and ground are response curves, not quotas or unlock conditions. */
public record SurfaceClimate(float ground, float cover, float vapor, float heat, float rain, float cloud,
                             float storage, float clarity) {
    public static final SurfaceClimate ASH = new SurfaceClimate(0, 0, 0, 0, 0, 0, 0, 0);
    static final float RAIN_START = .18f;
    private static final float BACKGROUND = .006f;
    private static final float MAX_CONDENSATION = .00096f;

    private static double sun(long dayTime) {
        return Math.sin(Math.floorMod(dayTime, 24000L) * (2 * Math.PI / 24000));
    }

    public static float nightCooling(long dayTime) {
        return Math.max(0, -(float) sun(dayTime));
    }

    public static float dailyHeat(long dayTime) {
        return (float) (sun(dayTime) * 8);
    }

    public static float baseline(long dayTime, int y) {
        return 40 + dailyHeat(dayTime) - MathHelper.clamp((y - 64) * .06f, -4, 9);
    }

    private static float capacity(float temperature) {
        return .62f * (float) Math.exp((temperature - 22) / 29);
    }

    public float temperature(long dayTime, int y) {
        return baseline(dayTime, y) + heat;
    }

    public float humidity(long dayTime, int y) {
        return humidityAt(temperature(dayTime, y));
    }

    float humidityAt(float temperature) {
        return Math.min(1, (BACKGROUND + vapor) / capacity(temperature));
    }

    // A lifted, cooling air mass has a much lower saturation capacity
    // than air at the ground. A front can lift it farther. This is a game
    // column parameter, not a claim that surface air condenses at 20% RH.
    float surplus(float ambient, float front) {
        return humidityAt(ambient + heat - 4 * front) - liftedCapacity(cover, storage);
    }

    private static float liftedCapacity(float canopy, float storedWater) {
        // Better wind convergence and deeper moist convection above a
        // persistent canopy lift the cloud farther than a sparse dry patch.
        return .205f - .016f * canopy - .011f * storedWater;
    }

    private static float shade(float density, float area) {
        return (float) -Math.expm1(-area * density);
    }

    // Five seconds of loaded time. Ground and cover respond locally. Deeper
    // storage builds slowly with complementary rooting depths and infiltration.
    SurfaceClimate evolve(float sand, float leaves, float water, float hotRock, float wind,
                          float ambient, float front, float storm, ClimateHabitat habitat, float regional,
                          boolean nearbyRain, float exchange) {
        float g = MathHelper.lerp(.12f, ground, shade(sand, 4));
        float c = MathHelper.lerp(.095f, cover, shade(leaves, 16));
        float wet = shade(water, 8);
        float breeze = wind * (1 - .5f * c);
        float retention = habitat.retention();
        float infiltration = Math.min(1, retention * g * c + wet * .9f);
        float soil = MathHelper.lerp(infiltration > storage ? .0038f : .018f, storage, infiltration);
        float equilibrium = 6 * hotRock - 4.5f * g - 4.5f * c - 2 * soil - 4 * wet - habitat.cooling();
        float h = MathHelper.lerp(.075f, heat, equilibrium);

        // Local transpiration is limited by available water. Increasing the
        // number of shallow roots cannot draw on a deep water supply.
        // Exposed stand edges intercept drifting mist, but crowding shares
        // the same finite flux among more shoots.
        float shallow = .019f * g + c * (.067f + .034f * (1 - g));
        float deep = (.070f + .14f * habitat.wetFoliage()) * c * soil;
        float supply = shallow + deep + habitat.incoming() + .24f * wet;
        float balance = supply * (1 - .38f * breeze);
        // The deep store represents twelve local air columns. Both
        // transpiration and rain transfer mass between these reservoirs.
        soil -= .032f * deep / 12;
        float moved = Math.max(0, vapor + exchange);
        float v = MathHelper.lerp(balance > moved ? .032f : .056f, moved, balance);
        float excess = Math.max(0, (v + BACKGROUND) / capacity(ambient + h - 4 * front) - liftedCapacity(c, soil));
        float potential = shade(excess, 58) * regional * (1 - storm);
        float stored = cloud;
        if (rain == 0 && !nearbyRain && potential > 0) {
            float condensed = Math.min(v, MAX_CONDENSATION * (float) Math.sqrt(potential));
            stored += condensed;
            v -= condensed;
        } else if (potential == 0) {
            stored = Math.max(0, stored - (.000048f + .00085f * (1 - c)));
        }

        // Rain consumes cloud water. A neighboring shower can trigger a
        // partially charged column, but still needs local lifting and moisture.
        float intensity = 0;
        if (rain > 0 || stored >= (nearbyRain ? RAIN_START / 2 : RAIN_START)) {
            // Once nucleated, a charged column can discharge faster than
            // it formed. A dry front still disperses it.
            float target = (float)Math.sqrt(potential) * Math.min(1, stored / .065f);
            intensity = MathHelper.lerp(.32f, rain, target);
            stored = Math.max(0, stored - .0035f);
            intensity = Math.min(intensity, stored / .012f);
            if (intensity < .001f) intensity = 0;
            float fallen = Math.min(stored, .012f * intensity);
            stored -= fallen;
            soil = Math.min(1, soil + fallen * g / 12);
        }

        // A separate aerosol balance. Vegetation traps dust over many days.
        // Rain washes some out, while bare ground and gales replenish it.
        float filter = retention * c * g;
        float removal = .00062f * filter * soil + .0015f * intensity;
        float loading = .00020f + .003f * (1 - filter) + .002f * storm;
        float clear = clarity + (1 - clarity) * removal - clarity * loading;
        if (g + c + v + Math.abs(h) + intensity + stored + soil + clear < .0001f) return ASH;
        return new SurfaceClimate(g, c, v, h, intensity, stored, soil, clear);
    }
}
