package net.thenotfish.alkimicraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.WorldRenderer;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.client.DustWeather;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WorldRenderer.class)
public abstract class DustSkyMixin {
    // Attenuate celestial bodies in the sky pass without changing world precipitation.
    @ModifyExpressionValue(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/world/ClientWorld;getRainGradient(F)F"))
    private float alkimicraft$veilSun(float rain) {
        var world = MinecraftClient.getInstance().world;
        if (world == null || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return rain;
        float veil = .52f - .3f * DustWeather.clarity() + .38f * DustWeather.storm() + .4f * DustWeather.rain();
        return Math.max(rain, Math.min(.95f, veil) * DustWeather.exposure());
    }
}
