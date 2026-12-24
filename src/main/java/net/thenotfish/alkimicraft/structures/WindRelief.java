package net.thenotfish.alkimicraft.structures;

import net.minecraft.util.math.MathHelper;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.minecraft.util.math.noise.SimplexNoiseSampler;
import net.minecraft.util.math.random.Random;

/** Sample in world coordinates so that a crest does not depend on chunk borders or generation order. */
final class WindRelief {
    // Same prevailing wind as the airborne ash in DustWeather.
    static final double WIND_X = Math.cos(AshWind.PREVAILING);
    static final double WIND_Z = Math.sin(AshWind.PREVAILING);
    private final SimplexNoiseSampler noise;

    WindRelief(long seed) {
        noise = new SimplexNoiseSampler(Random.create(seed ^ 0xe79b9a63b57L));
    }

    private double sample(double u, double v) {
        return noise.sample(u + noise.originX, v + noise.originZ);
    }

    double height(int x, int z, boolean yardang, double strength) {
        double u = x * WIND_X + z * WIND_Z;
        double v = z * WIND_X - x * WIND_Z;
        return yardang ? ridge(u, v, strength) : dune(u, v);
    }

    private double dune(double u, double v) {
        // Bend the crests and vary sand supply independently, leaving some open flats.
        double drift = 15 * sample(u / 190, v / 135) + 4 * sample(u / 108, v / 63);
        double sand = 10 + 6 * sample(u / 128 + 51, v / 93) + 3 * sample(u / 220, v / 196 + 62);
        double main = profile((u + drift) / 54);
        double small = profile((u - .26 * v + drift * .5) / 23);
        return Math.max(0, sand * main + 2.4 * small - 1);
    }

    // A long rising windward slope, a sharp lip, then a shorter slip face.
    private static double profile(double phase) {
        double p = phase - Math.floor(phase);
        if (p > .72) return (1 - p) / .28;
        double rise = p / .72;
        return rise * (.56 + .44 * rise);
    }

    private double ridge(double u, double v, double strength) {
        // Erosion cuts parallel lanes. Stagger the breaks independently along each lane.
        double cross = v + 5 * sample(u / 143, v / 97) + 1.3 * sample(u / 43, v / 32);
        int lane = MathHelper.floor(cross / 21);
        double along = u + 72 * sample(lane * 1.73, 31) + 8 * sample(u / 110, v / 85);
        int segment = MathHelper.floor(along / 96);
        double size = sample(segment * 1.37, lane * 1.71);
        double offset = sample(segment * 1.13 + 24, lane * 2.31);
        double axis = cross - (lane + .5) * 21 - 1.6 * offset;

        // A steep rounded nose and a low tapering tail. The flanks retreat faster
        // than the resistant upper beds, leaving steep walls on a sloping apron.
        double head = along - segment * 96 - 16 - 4 * offset;
        double tail = 9 + 51 * strength + 14 * size * strength;
        double t = head < 0 ? head / (5 + 6 * strength) : head / tail;
        if (Math.abs(t) >= 1) return 0;
        double width = (3.5 + 4.7 * strength + 1.7 * size) * Math.sqrt(1 - t * t) * (1 - .42 * Math.max(0, t));
        double weathering = sample(u / 14, v / 11) + .45 * sample(u / 5, v / 4);
        double edge = width - Math.abs(axis) + weathering;
        if (edge <= 0) return 0;
        double spine = (4 + 9 * strength + 4 * size) * Math.min(1, 1.25 * (1 - t * t)) + 1.4 * sample(u / 26, v / 18);
        double wall = edge < 1.8 ? edge * 1.35 : 2.43 + (edge - 1.8) * 4;
        return Math.max(0, Math.min(wall, spine - .33 * Math.abs(axis)));
    }
}
