package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;

/** The stone pestle is part of the mortar. Each stroke processes up to four whole batches. */
public final class StoneMortar extends Block {
    private static final MapCodec<StoneMortar> CODEC = createCodec(StoneMortar::new);
    private static final VoxelShape SHAPE = VoxelShapes.union(
            createCuboidShape(3, 0, 3, 13, 4, 13),
            createCuboidShape(2, 4, 2, 14, 9, 14),
            createCuboidShape(8, 9, 6, 13, 14, 10));

    public StoneMortar() { this(Settings.create().strength(1.2f).nonOpaque().sounds(BlockSoundGroup.STONE)); }
    private StoneMortar(Settings settings) { super(settings); }
    @Override protected MapCodec<StoneMortar> getCodec() { return CODEC; }

    @Override protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        return SHAPE;
    }

    // Never put freshly made gravel into either hand. Holding use would immediately mill it again.
    // Only consume the batches we actually found room for, including with a full hotbar.
    private static int store(PlayerInventory inventory, ItemStack result) {
        int count = result.getCount(), empty = -1;
        for (int i = 0; i < inventory.main.size() && !result.isEmpty(); i++) {
            if (i == inventory.selectedSlot) continue;
            var stack = inventory.main.get(i);
            if (stack.isEmpty()) {
                if (empty < 0) empty = i;
            } else if (stack.getCount() < stack.getMaxCount() && ItemStack.areItemsAndComponentsEqual(stack, result)) {
                // Creative inventory insertion discards an oversized remainder.
                inventory.insertStack(i, result.split(stack.getMaxCount() - stack.getCount()));
            }
        }
        if (!result.isEmpty() && empty >= 0) inventory.insertStack(empty, result);
        return count - result.getCount();
    }

    @Override protected ItemActionResult onUseWithItem(ItemStack stack, BlockState state, World world, BlockPos pos,
                                                       PlayerEntity player, Hand hand, BlockHitResult hit) {
        var recipe = Grinding.match(stack);
        if (recipe == null) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ItemActionResult.FAIL;
        if (world instanceof ServerWorld server) {
            int batches = store(player.getInventory(), new ItemStack(recipe.product(), recipe.batches(stack)));
            stack.decrementUnlessCreative(batches * recipe.cost(), player);
            var sound = batches > 0 ? SoundEvents.BLOCK_GRINDSTONE_USE : SoundEvents.BLOCK_STONE_HIT;
            server.playSound(null, pos, sound, SoundCategory.BLOCKS, batches > 0 ? .45f : .15f,
                    recipe.cost() > 1 ? .7f : .95f);
            var chips = batches > 0 ? recipe.product().getDefaultStack() : stack.copyWithCount(1);
            server.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, chips),
                    pos.getX() + .5, pos.getY() + .6, pos.getZ() + .5, 2 + batches, .12, .05, .12, .02);
        }
        return ItemActionResult.success(world.isClient);
    }
}
