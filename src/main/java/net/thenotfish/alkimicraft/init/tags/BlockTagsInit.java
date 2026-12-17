package net.thenotfish.alkimicraft.init.tags;

import net.minecraft.block.Block;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;

public class BlockTagsInit {
    public static final TagKey<Block> DESERT_POPLAR_LOGS = TagKey.of(RegistryKeys.BLOCK, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_logs"));
    public static final TagKey<Block> WOODEN_BARREL = TagKey.of(RegistryKeys.BLOCK,Identifier.of(AlkimiCraft.MOD_ID, "wooden_barrel"));

    public static void init(){}
}
