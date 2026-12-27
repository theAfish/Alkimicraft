package net.thenotfish.alkimicraft.weather;

import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.BiomeTags;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeKeys;

/** Climatic boundary conditions, independent of the plant community. The
 * fixed ash flats receive very little external moisture. Future wetter
 * biomes can import water without making dry grasses a source of it. */
record ClimateHabitat(float incoming, float cooling, float wetFoliage, float retention) {
    enum Background {
        ASH(0, 0), COOL_DRY(0, 2), TEMPERATE(.055f, 3), FOREST(.12f, 4), HUMID(.21f, 3);

        final float incoming, cooling;
        Background(float incoming, float cooling) {
            this.incoming = incoming;
            this.cooling = cooling;
        }

        static Background from(RegistryEntry<Biome> biome) {
            var type = biome.value();
            if (!type.hasPrecipitation()) return type.getTemperature() >= 1.8f ? ASH : COOL_DRY;
            if (biome.isIn(BiomeTags.IS_JUNGLE) || biome.matchesKey(BiomeKeys.SWAMP)
                    || biome.matchesKey(BiomeKeys.MANGROVE_SWAMP)) return HUMID;
            if (biome.isIn(BiomeTags.IS_FOREST) || biome.isIn(BiomeTags.IS_TAIGA)) return FOREST;
            return TEMPERATE;
        }
    }

    static ClimateHabitat sample(ClimateSurvey.Surface s, float area, Background background) {
        float wet = s.plants > 0 ? s.marsh / s.plants : 0;
        float access = s.retention(area);
        // Reeds and moisture-loving herbs recycle water from a wet bed.
        // Cover alone does not fill a dry marsh. Open water can evaporate
        // without leaves, but needs contiguous vegetation to recycle rain.
        float available = Math.min(1, 5 * s.water + 3 * background.incoming);
        float roots = Math.max(access, wet * available * DryClimate.smooth((area - 8) / 20));
        return new ClimateHabitat(background.incoming, background.cooling, wet, roots);
    }
}
