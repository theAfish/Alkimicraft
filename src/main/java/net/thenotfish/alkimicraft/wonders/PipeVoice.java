package net.thenotfish.alkimicraft.wonders;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.BlockState;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Util;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.client.DustWeather;
import net.thenotfish.alkimicraft.weather.AshWind;

/** Local, positional breaths at exposed pipe mouths. No ticking sound entities. */
public final class PipeVoice {
    private static final SoundEvent BREATH = SoundEvent.of(AlkimiCraft.id("block.wind_organ.breath"));
    private static final SoundEvent GALE = SoundEvent.of(AlkimiCraft.id("block.wind_organ.gale"));
    private static long nextBreathMs;

    private PipeVoice() {}

    public static void init() {
        Registry.register(Registries.SOUND_EVENT, BREATH.getId(), BREATH);
        Registry.register(Registries.SOUND_EVENT, GALE.getId(), GALE);
    }

    @Environment(EnvType.CLIENT)
    public static void breathe(BlockState state, World world, BlockPos pos, Random random) {
        if (!world.isClient() || world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return;
        // One cooldown across nearby tips. Audio plays in real time even at accelerated tick rates.
        long now = Util.getMeasuringTimeMs();
        if (now < nextBreathMs) return;
        if (random.nextInt(3) != 0 || !world.isAir(pos.up())) return;

        // Sample above the rim, not inside the collision shape. Follow /alkidust previews too.
        var actual = AshWind.forecast(world.getTime());
        float storm = DustWeather.storm();
        var weather = new AshWind.Weather(actual.angle(), actual.breeze(), storm);
        float wind = AshWind.strength(world, pos.up(), weather);
        if (wind < .16f) return;

        int height = 1;
        while (height < 8 && world.getBlockState(pos.down(height)).isOf(state.getBlock())) height++;
        int width = state.get(AshWonders.THICKNESS);
        float pitch = 1.20f - .12f * (width - 1) - .03f * (height - 1)
                + .06f * wind + .05f * (random.nextFloat() - .5f);
        float drive = storm * wind;
        // About one layer in a breeze, up to four overlapping tails in a gale.
        nextBreathMs = now + Math.round(3100 - 1800 * drive) + random.nextInt(1000);
        world.playSound(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5,
                drive > .45f ? GALE : BREATH, SoundCategory.BLOCKS, .23f + .32f * wind, pitch, false);
        AshWondersClient.exhale(pos, weather, wind, random);
    }
}
