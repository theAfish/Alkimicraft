package net.thenotfish.alkimicraft.init;

import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.entities.HarvestFrameEntity;
import net.thenotfish.alkimicraft.blocks.entities.WindVaneEntity;
import net.thenotfish.alkimicraft.blocks.entities.WinnowerEntity;
import net.thenotfish.alkimicraft.blocks.entities.GrindingTableEntity;
import net.thenotfish.alkimicraft.blocks.entities.MicroscopeEntity;
import net.thenotfish.alkimicraft.blocks.entities.PackingTableBlockEntity;
import net.thenotfish.alkimicraft.blocks.entities.TipiFireEntity;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;

import net.thenotfish.alkimicraft.blocks.entities.PressEntity;

public class BlockEntityInit {
    public static final BlockEntityType<WinnowerEntity> WINNOWER = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            AlkimiCraft.id("winnower"), FabricBlockEntityTypeBuilder.create(WinnowerEntity::new, BlockInit.WINNOWER).build(null));
    public static final BlockEntityType<WindVaneEntity> WIND_VANE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            AlkimiCraft.id("wind_vane"), FabricBlockEntityTypeBuilder.create(WindVaneEntity::new, BlockInit.WIND_VANE).build(null));
    public static final BlockEntityType<GrindingTableEntity> GRINDING_TABLE = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            AlkimiCraft.id("grinding_table"), FabricBlockEntityTypeBuilder.create(GrindingTableEntity::new, BlockInit.GRINDING_TABLE).build(null));
    public static final BlockEntityType<HarvestFrameEntity> HARVEST_FRAME = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            AlkimiCraft.id("harvest_frame"), FabricBlockEntityTypeBuilder.create(HarvestFrameEntity::new, BlockInit.HARVEST_FRAME).build(null));
    public static final BlockEntityType<PressEntity> PRESS = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            AlkimiCraft.id("plume_press"), FabricBlockEntityTypeBuilder.create(PressEntity::new, BlockInit.PRESS).build(null));
    public static BlockEntityType<PackingTableBlockEntity> PACKING_TABLE_BLOCK_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of(AlkimiCraft.MOD_ID, "packing_table"), FabricBlockEntityTypeBuilder.create(PackingTableBlockEntity::new, BlockInit.PACKING_TABLE).build(null));
    public static BlockEntityType<WoodenBarrelEntity> WOODEN_BARREL_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of(AlkimiCraft.MOD_ID, "wooden_barrel"), FabricBlockEntityTypeBuilder.create(WoodenBarrelEntity::new, BlockInit.WOODEN_BARREL, BlockInit.WOODEN_BARREL_WATER, BlockInit.WOODEN_BARREL_SEWAGE).build(null));
    public static BlockEntityType<TipiFireEntity> TIPI_FIRE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of(AlkimiCraft.MOD_ID,"tipi_fire"), FabricBlockEntityTypeBuilder.create(TipiFireEntity::new, BlockInit.TIPI_FIRE).build(null));
    public static BlockEntityType<MicroscopeEntity> MICROSCOPE_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE, Identifier.of(AlkimiCraft.MOD_ID,"microscope"), FabricBlockEntityTypeBuilder.create(MicroscopeEntity::new, BlockInit.MICROSCOPE).build(null));

    public static void init(){

    }
}
