package net.thenotfish.alkimicraft.water;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.LoamySandBlock;

/** Game units per block and ticks per unit. Storage, intake and drainage are independent. */
enum SoilProfile {
    SAND("fast_drainage", 3, 1, 6, 6),
    LOAMY_SAND("medium_drainage", 3, 2, 10, 24),
    SOIL("slow_drainage", 4, 3, 14, 60),
    FINE_ASH("fine_ash", 5, 5, 10, 0),
    SOLID(null, 0, 0, 0, 0);

    final TagKey<Block> tag;
    final int capacity, retained, intakeTicks, drainageTicks;

    SoilProfile(String name, int capacity, int retained, int intake, int drainage) {
        this.tag = name == null ? null : TagKey.of(RegistryKeys.BLOCK, AlkimiCraft.id("water/" + name));
        this.capacity = capacity;
        this.retained = retained;
        this.intakeTicks = intake;
        this.drainageTicks = drainage;
    }

    static SoilProfile of(BlockState state) {
        if (LoamySandBlock.exposed(state)) return SOLID;
        if (state.isIn(FINE_ASH.tag)) return FINE_ASH;
        if (state.isIn(SAND.tag)) return SAND;
        if (state.isIn(LOAMY_SAND.tag)) return LOAMY_SAND;
        if (state.isIn(SOIL.tag)) return SOIL;
        return SOLID;
    }
}
