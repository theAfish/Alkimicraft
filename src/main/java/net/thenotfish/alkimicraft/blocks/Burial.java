package net.thenotfish.alkimicraft.blocks;

import java.util.List;
import java.util.Optional;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.EnumProperty;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.StringIdentifiable;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.wonders.AshWonders;
import net.thenotfish.alkimicraft.wonders.PioneerCrown;

/** One recoverable outer layer. Exposed faces are a rendering detail, not saved progress. */
public enum Burial implements StringIdentifiable {
    NONE("none"), ASH("ash"), SAND("sand"), STONE("stone"), LOAM("loam");

    private final String id;

    Burial(String id) { this.id = id; }
    @Override public String asString() { return id; }

    // Keep the old key on inverted roots so palette entries survive a world upgrade.
    // Decode both boolean values without multiplying the states by a legacy flag.
    public static final EnumProperty<Burial> ROOT_COVER = new EnumProperty<>("in_ash", Burial.class,
            List.of(NONE, ASH, SAND, STONE)) {
        @Override public Optional<Burial> parse(String value) {
            return switch (value) {
                case "true" -> Optional.of(ASH);
                case "false" -> Optional.of(NONE);
                default -> super.parse(value);
            };
        }
    };
    public static final EnumProperty<Burial> CHANNEL_COVER =
            EnumProperty.of("burial", Burial.class, NONE, ASH, SAND);

    public static Burial of(BlockState state) {
        if (state.contains(ROOT_COVER)) return state.get(ROOT_COVER);
        if (state.contains(CHANNEL_COVER)) return state.get(CHANNEL_COVER);
        if (state.getBlock() instanceof LoamySandBlock && state.get(LoamySandBlock.ROOTED)
                && !LoamySandBlock.exposed(state)) return LOAM;
        return NONE;
    }

    /** Only plain, unworked material can be displaced by a growing vein. */
    public static Burial material(BlockState state) {
        if (state.isOf(BlockInit.ASH_BLOCK) && state.get(AshBlock.CLEANED) == 0) return ASH;
        if (state.isOf(Blocks.SAND)) return SAND;
        if (state.isOf(Blocks.STONE)) return STONE;
        return NONE;
    }

    public static BlockState uncover(BlockState state) {
        if (state.contains(ROOT_COVER)) return state.with(ROOT_COVER, NONE);
        if (state.contains(CHANNEL_COVER)) return state.with(CHANNEL_COVER, NONE);
        if (of(state) == LOAM) return state.with(LoamySandBlock.EXPOSED, true);
        return state;
    }

    /** Indexed by the six direction bits. Build once for each branch thickness. */
    public static VoxelShape[] branchShapes(int radius) {
        int min = 8 - radius, max = 8 + radius;
        var shapes = new VoxelShape[64];
        shapes[0] = Block.createCuboidShape(min, min, min, max, max, max);
        for (var face : Direction.values()) {
            int bit = 1 << face.ordinal();
            int x = face.getOffsetX() * min, y = face.getOffsetY() * min, z = face.getOffsetZ() * min;
            var arm = Block.createCuboidShape(min + Math.min(x, 0), min + Math.min(y, 0), min + Math.min(z, 0),
                    max + Math.max(x, 0), max + Math.max(y, 0), max + Math.max(z, 0));
            for (int mask = 0; mask < bit; mask++) shapes[mask | bit] = VoxelShapes.union(shapes[mask], arm);
        }
        return shapes;
    }

    private ItemStack yieldStack() {
        return switch (this) {
            // A vein binds the entire ash block as soon as it grows through it.
            case ASH -> new ItemStack(AshWonders.BOUND);
            case SAND -> new ItemStack(Items.SAND);
            case STONE -> new ItemStack(Items.COBBLESTONE);
            case LOAM -> new ItemStack(ItemInit.LOAMY_SAND);
            case NONE -> ItemStack.EMPTY;
        };
    }

    public static ItemActionResult strip(ItemStack tool, BlockState state, World world, BlockPos pos,
                                         PlayerEntity player, Hand hand, BlockHitResult hit) {
        var layer = of(state);
        if (layer == NONE || !tool.isIn(layer == STONE ? ItemTags.PICKAXES : ItemTags.SHOVELS)
                || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)
                || world.getBlockState(pos.up()).getBlock() instanceof PioneerCrown)
            return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (world.isClient) return ItemActionResult.success(true);
        var bare = uncover(state);
        if (world.getBlockState(pos) != state || !world.setBlockState(pos, bare, Block.NOTIFY_ALL))
            return ItemActionResult.FAIL;
        if (!player.isCreative()) {
            if (world.getGameRules().getBoolean(GameRules.DO_TILE_DROPS))
                player.getInventory().offerOrDrop(layer.yieldStack());
            tool.damage(1, player, LivingEntity.getSlotForHand(hand));
        }
        world.playSound(null, pos, layer == STONE ? SoundEvents.BLOCK_STONE_BREAK : SoundEvents.ITEM_SHOVEL_FLATTEN,
                SoundCategory.BLOCKS, .8f, 1f);
        world.emitGameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Emitter.of(player, bare));
        return ItemActionResult.success(false);
    }
}
