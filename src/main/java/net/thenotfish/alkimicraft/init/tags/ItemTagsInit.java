package net.thenotfish.alkimicraft.init.tags;

import net.minecraft.item.Item;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;

public class ItemTagsInit {
    public static final TagKey<Item> BURNABLE_ITEMS = TagKey.of(RegistryKeys.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "burnable_items"));
    public static final TagKey<Item> DESERT_POPLAR_LOGS = TagKey.of(RegistryKeys.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "desert_poplar_logs"));
        public static final TagKey<Item> PICKAXES = TagKey.of(RegistryKeys.ITEM, Identifier.of(AlkimiCraft.MOD_ID, "pickaxes"));

    public static void init(){}
}
