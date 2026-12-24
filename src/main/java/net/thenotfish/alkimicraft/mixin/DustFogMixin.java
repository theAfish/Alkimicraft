package net.thenotfish.alkimicraft.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.enums.CameraSubmersionType;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.math.MathHelper;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.client.DustWeather;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BackgroundRenderer.class)
public abstract class DustFogMixin {
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/util/CubicSampler;sampleColor(Lnet/minecraft/util/math/Vec3d;Lnet/minecraft/util/CubicSampler$RgbFetcher;)Lnet/minecraft/util/math/Vec3d;"))
    private static Vec3d alkimicraft$air(Vec3d fog) {
        return DustWeather.tint(fog, true);
    }

    @Inject(method = "applyFog", at = @At("TAIL"))
    private static void alkimicraft$dust(Camera camera, BackgroundRenderer.FogType type, float distance,
                                         boolean thick, float delta, CallbackInfo ci) {
        var entity = camera.getFocusedEntity();
        if (entity == null || entity.getWorld().getRegistryKey() != AlkimiCraft.WORLD_KEY
                || camera.getSubmersionType() != CameraSubmersionType.NONE || thick
                || DustWeather.exposure() < .01f) return;
        if (entity instanceof LivingEntity living && (living.hasStatusEffect(StatusEffects.BLINDNESS)
                || living.hasStatusEffect(StatusEffects.DARKNESS))) return;

        float storm = DustWeather.storm();
        float exposure = DustWeather.exposure();
        float end = RenderSystem.getShaderFogEnd();
        if (type == BackgroundRenderer.FogType.FOG_SKY) {
            RenderSystem.setShaderFogEnd(MathHelper.lerp(exposure * storm, end, Math.min(end, 19)));
            return;
        }
        float start = RenderSystem.getShaderFogStart();
        float haze = Math.min(122 + 52 * DustWeather.clarity(), end * .98f);
        haze = MathHelper.lerp(DustWeather.rain(), haze, Math.min(haze, 60));
        float visibility = MathHelper.lerp(storm, haze, Math.min(haze, 23));
        float near = MathHelper.lerp(storm, Math.min(24, haze * .32f), 1.5f);
        RenderSystem.setShaderFogStart(MathHelper.lerp(exposure, start, Math.min(start, near)));
        RenderSystem.setShaderFogEnd(MathHelper.lerp(exposure, end, visibility));
    }
}
