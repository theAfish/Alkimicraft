package net.thenotfish.alkimicraft.init;

import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.block.Blocks;
import net.minecraft.loot.LootPool;
import net.minecraft.loot.entry.ItemEntry;
import net.minecraft.loot.provider.number.BinomialLootNumberProvider;

public class LootTableInit {

    private static final net.minecraft.registry.RegistryKey<net.minecraft.loot.LootTable> GRASS_BLOCK_LOOT_TABLE_ID = Blocks.GRASS_BLOCK.getLootTableKey();

    public static void init(){
        LootTableEvents.MODIFY.register((id, table, source, registries) -> {
            if (source.isBuiltin() && GRASS_BLOCK_LOOT_TABLE_ID.equals(id)) {
                LootPool.Builder poolBuilder = LootPool.builder()
                        .rolls(BinomialLootNumberProvider.create(1, 0.1f))
                        .with(ItemEntry.builder(ItemInit.GRASS_SEEDS));

                table.pool(poolBuilder);
            }
        });
    }

}
