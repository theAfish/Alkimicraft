package net.thenotfish.alkimicraft.init;

import java.util.Optional;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.block.SaplingGenerator;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.world.biome.BiomeKeys;
import net.minecraft.world.gen.GenerationStep;
import net.minecraft.world.gen.feature.*;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.structures.*;

public class StructureInit {
    public static final SaplingGenerator DESERT_POPLAR = sapling("desert_poplar");
    public static final SaplingGenerator STAR_LAUREL = sapling("star_laurel_tree");

    private static SaplingGenerator sapling(String name) {
        return new SaplingGenerator(AlkimiCraft.id(name).toString(), Optional.empty(),
                Optional.of(RegistryKey.of(RegistryKeys.CONFIGURED_FEATURE, AlkimiCraft.id(name))), Optional.empty());
    }

    public static void init() {
        Registry.register(Registries.FEATURE, AlkimiCraft.id("dead_oak_woods"), new DeadOakWoodsFeature(DefaultFeatureConfig.CODEC));
        Registry.register(Registries.FEATURE, AlkimiCraft.id("iron_root"), new IronRootFeature(DefaultFeatureConfig.CODEC));
        Registry.register(Registries.FEATURE, AlkimiCraft.id("toxic_sewage_lake"), new LakeFeature(LakeFeature.Config.CODEC));
        Registry.register(Registries.FEATURE, AlkimiCraft.id("lava_lake_with_deposit"), new RandomBarrierLakeFeature(RandomBarrierLakeFeature.Config.CODEC));
        Registry.register(Registries.FEATURE, AlkimiCraft.id("jujube_tree"), new JujubeTreeFeature(DefaultFeatureConfig.CODEC));
        Registry.register(Registries.FEATURE, AlkimiCraft.id("pencil_plant"), new PencilPlantFeature(DefaultFeatureConfig.CODEC));
        Registry.register(Registries.FEATURE, AlkimiCraft.id("laurel_with_snow_lantern"), new LaurelAndLanternFeature(DefaultFeatureConfig.CODEC));
        Registry.register(Registries.FEATURE, AlkimiCraft.id("charred_wood"), new PillarFeature(DefaultFeatureConfig.CODEC, BlockInit.CHARRED_LOG.getDefaultState(), 7));
        Registry.register(Registries.FEATURE, AlkimiCraft.id("mushroom_rock"), new MushroomRockFeature(DefaultFeatureConfig.CODEC));

        BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Feature.UNDERGROUND_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE, Identifier.of(AlkimiCraft.MOD_ID, "iron_root")));

        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.DESERT), GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar")));

        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.OLD_GROWTH_BIRCH_FOREST), GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                Identifier.of(AlkimiCraft.MOD_ID, "star_laurel")));

        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.FLOWER_FOREST, BiomeKeys.FOREST, BiomeKeys.WINDSWEPT_FOREST), GenerationStep.Feature.VEGETAL_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                        Identifier.of(AlkimiCraft.MOD_ID, "jujube_tree")));

        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.DESERT), GenerationStep.Feature.VEGETAL_DECORATION,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                        Identifier.of(AlkimiCraft.MOD_ID, "pencil_plant")));

        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.BADLANDS, BiomeKeys.WOODED_BADLANDS, BiomeKeys.ERODED_BADLANDS, BiomeKeys.SAVANNA_PLATEAU, BiomeKeys.DESERT), GenerationStep.Feature.UNDERGROUND_ORES,
                RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                        Identifier.of(AlkimiCraft.MOD_ID, "lava_lake_with_deposit")));

        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.WINDSWEPT_SAVANNA, BiomeKeys.WINDSWEPT_FOREST, BiomeKeys.SAVANNA_PLATEAU, BiomeKeys.WINDSWEPT_GRAVELLY_HILLS), GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                Identifier.of(AlkimiCraft.MOD_ID, "copper_elsholtzia")));

        BiomeModifications.addFeature(BiomeSelectors.includeByKey(BiomeKeys.DESERT), GenerationStep.Feature.VEGETAL_DECORATION, RegistryKey.of(RegistryKeys.PLACED_FEATURE,
                Identifier.of(AlkimiCraft.MOD_ID, "sea_buckthorn")));
    }
}
