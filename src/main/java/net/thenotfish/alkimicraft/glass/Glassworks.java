package net.thenotfish.alkimicraft.glass;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.block.*;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.piston.PistonBehavior;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.item.*;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;

import java.util.List;

public final class Glassworks {
    private Glassworks() {}

    public static final Item GLASSWORT_SPRIG = material("glasswort_sprig");
    public static final Item SODA_ASH = material("soda_ash");
    public static final Item POTASH = material("potash");
    public static final Item GLASS_BATCH = material("glass_batch");
    public static final Item UNFIRED_BLOWPIPE = material("unfired_blowpipe");
    public static final Item CLAY_BLOWPIPE = item("clay_blowpipe", new Blowpipe(6));
    public static final Item IRON_BLOWPIPE = item("iron_blowpipe", new Blowpipe(96));
    public static final Item STONE_HAMMER = material("stone_hammer", new Item.Settings().maxDamage(72));
    public static final Item HOT_IRON = material("hot_iron", new Item.Settings().maxCount(1));

    public static final Block STONE_ANVIL = block("stone_anvil", new StoneAnvil(masonry()));
    public static final Block KILN_BRICKS = block("kiln_bricks", new KilnBricks(masonry()));
    public static final Block KILN_CROWN = block("kiln_crown", new KilnCrown(masonry().nonOpaque()));
    public static final Block GLASS_KILN = block("glass_kiln", new GlassKiln(masonry().nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK).luminance(s -> switch (s.get(GlassKiln.STAGE)) {
                case 2 -> 6;
                case 3 -> 11;
                case 4 -> 14;
                default -> 0;
            })));
    public static final Block ANNEALING_CHAMBER = block("annealing_chamber", new AnnealingChamber(masonry().nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK).luminance(s -> s.get(GlassKiln.STAGE) % 2 == 1 ? 7 : 0)));
    public static final Block ROUND_FLASK = flask("round_flask", 0);
    public static final Block DEW_FLASK = flask("dew_flask", 2);
    public static final Block GLOW_FLASK = flask("glow_flask", 13);
    public static final Block DISTILLED_FLASK = flask("distilled_flask", 0);
    // The vanilla bottle remains the only inventory item for these four positions.
    public static final Block SMALL_BOTTLES = Registry.register(Registries.BLOCK, AlkimiCraft.id("small_bottles"),
            new SmallBottles(AbstractBlock.Settings.create().strength(.2f).nonOpaque().noCollision()
                    .sounds(BlockSoundGroup.GLASS).pistonBehavior(PistonBehavior.DESTROY)));
    public static final Block SAND_BATH = block("sand_bath", new SandBath(masonry().nonOpaque()
            .luminance(s -> s.get(net.minecraft.state.property.Properties.LIT) ? 10 : 0)
            .pistonBehavior(PistonBehavior.BLOCK)));
    public static final Block RETORT = block("retort", new Retort(AbstractBlock.Settings.create().strength(.35f)
            .nonOpaque().sounds(BlockSoundGroup.GLASS).pistonBehavior(PistonBehavior.BLOCK)));
    public static final Block EVAPORATING_DISH = block("evaporating_dish", new EvaporatingDish(masonry().nonOpaque()
            .pistonBehavior(PistonBehavior.BLOCK)));

    public static final BlockEntityType<KilnEntity> KILN_ENTITY = Registry.register(Registries.BLOCK_ENTITY_TYPE,
            AlkimiCraft.id("glass_kiln"), FabricBlockEntityTypeBuilder.create(KilnEntity::new, GLASS_KILN).build(null));

    public static void init() {
        UseBlockCallback.EVENT.register(SmallBottles::place);
    }

    private static AbstractBlock.Settings masonry() {
        return AbstractBlock.Settings.create().strength(1.8f, 6).mapColor(MapColor.TERRACOTTA_ORANGE)
                .sounds(BlockSoundGroup.STONE);
    }

    private static Block flask(String name, int light) {
        return block(name, new FlaskBlock(AbstractBlock.Settings.create().strength(.25f).nonOpaque()
                .sounds(BlockSoundGroup.GLASS).luminance(s -> light).pistonBehavior(PistonBehavior.DESTROY)));
    }

    static void hint(List<Text> lines, String key) {
        lines.add(Text.translatable("glass.hint." + key).formatted(Formatting.GRAY));
    }

    private static Block block(String path, Block block) {
        Registry.register(Registries.BLOCK, AlkimiCraft.id(path), block);
        item(path, new BlockItem(block, new Item.Settings()) {
            @Override public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> lines, TooltipType type) {
                hint(lines, path);
                if (block == GLASS_KILN) hint(lines, "stoking");
            }
        });
        return block;
    }

    private static Item material(String path) {
        return material(path, new Item.Settings());
    }

    private static Item material(String path, Item.Settings settings) {
        return item(path, new Item(settings) {
            @Override public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> lines, TooltipType type) {
                hint(lines, path);
            }
        });
    }

    private static Item item(String path, Item item) {
        return Registry.register(Registries.ITEM, AlkimiCraft.id(path), item);
    }

    // Deadlines travel with the workpiece through inventory changes and storage.
    static boolean isHot(World world, ItemStack stack) {
        return world != null && stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT)
                .copyNbt().getLong("HotUntil") > world.getTime();
    }

    static ItemStack hotIron(World world) {
        var billet = HOT_IRON.getDefaultStack();
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, billet, n -> n.putLong("HotUntil", world.getTime() + 900));
        return billet;
    }
}
