package net.thenotfish.alkimicraft.weather;

import net.minecraft.util.math.Vec3d;

/** Pure presentation functions, shared by the renderer and headless checks. */
public final class SkyOptics {
    private SkyOptics() {}
    private static final Vec3d CLEAR_FOG = new Vec3d(.54, .60, .61);
    private static final Vec3d CLEAR_SKY = new Vec3d(.25, .45, .62);
    private static final Vec3d CLOUD_FOG = new Vec3d(.38, .40, .35);
    private static final Vec3d CLOUD_SKY = new Vec3d(.22, .26, .26);

    public static float follow(float current, float regional) {
        return current + (regional - current) * .008f;
    }

    public static Vec3d tint(Vec3d original, boolean fog, float light, float clarity, float storm, float rain) {
        var clear = fog ? CLEAR_FOG : CLEAR_SKY;
        var cloud = fog ? CLOUD_FOG : CLOUD_SKY;
        return original.lerp(clear.multiply(light), clarity * (1 - storm))
                .lerp(cloud.multiply(light), rain);
    }
}
