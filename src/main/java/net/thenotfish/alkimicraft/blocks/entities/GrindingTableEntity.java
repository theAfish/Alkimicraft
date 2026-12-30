package net.thenotfish.alkimicraft.blocks.entities;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.inventory.SidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.particle.ItemStackParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.thenotfish.alkimicraft.blocks.Grinding;
import net.thenotfish.alkimicraft.blocks.GrindingTable;
import net.thenotfish.alkimicraft.init.BlockEntityInit;

/** Hoppers feed the top and drain the tray. A player supplies the force for one revolution. */
public final class GrindingTableEntity extends BlockEntity implements ImplementedInventory, SidedInventory {
    private static final int INPUT = 0, TRAY = 1;
    private static final int[] IN = {INPUT}, OUT = {TRAY};
    private final DefaultedList<ItemStack> items = DefaultedList.ofSize(2, ItemStack.EMPTY);

    public GrindingTableEntity(BlockPos pos, BlockState state) {
        super(BlockEntityInit.GRINDING_TABLE, pos, state);
    }

    @Override public DefaultedList<ItemStack> getItems() { return items; }
    public ItemStack feed() { return getStack(INPUT); }
    public ItemStack tray() { return getStack(TRAY); }
    @Override public boolean canPlayerUse(PlayerEntity player) { return Inventory.canPlayerUse(this, player); }
    @Override public int[] getAvailableSlots(Direction side) { return side == Direction.UP ? IN : OUT; }
    @Override public boolean isValid(int slot, ItemStack stack) { return slot == INPUT && Grinding.forTable(stack) != null; }
    @Override public boolean canInsert(int slot, ItemStack stack, Direction side) {
        return side == Direction.UP && isValid(slot, stack);
    }
    @Override public boolean canExtract(int slot, ItemStack stack, Direction side) {
        return side != Direction.UP && slot == TRAY;
    }

    private void chips(ServerWorld world, ItemStack stack, boolean atTop) {
        if (stack.isEmpty()) return;
        world.spawnParticles(new ItemStackParticleEffect(ParticleTypes.ITEM, stack.copyWithCount(1)),
                pos.getX() + .5, pos.getY() + (atTop ? .91 : .5), pos.getZ() + (atTop ? .5 : .05),
                3, .08, .025, .03, .015);
    }

    private void blocked(ServerWorld world, ItemStack obstacle, boolean atTop) {
        chips(world, obstacle, atTop);
        world.playSound(null, pos, atTop ? SoundEvents.BLOCK_STONE_HIT : SoundEvents.BLOCK_WOOD_HIT,
                SoundCategory.BLOCKS, .24f, .7f);
    }

    public void use(ServerWorld world, PlayerEntity player, ItemStack stack, boolean top) {
        if (!top || player.isSneaking()) {
            int slot = top ? INPUT : TRAY;
            if (stack.isEmpty() && !getStack(slot).isEmpty()) {
                player.getInventory().offerOrDrop(removeStack(slot));
                world.playSound(null, pos, SoundEvents.BLOCK_GRAVEL_HIT, SoundCategory.BLOCKS, .45f, 1.3f);
            }
            return;
        }
        if (getCachedState().get(GrindingTable.PHASE) != 0) return;
        var input = feed();
        if (!stack.isEmpty()) {
            if (!isValid(INPUT, stack) || !input.isEmpty() && !ItemStack.areItemsAndComponentsEqual(stack, input)) {
                blocked(world, input, true);
                return;
            }
            if (!roomFor(Grinding.forTable(stack))) {
                blocked(world, tray(), false);
                return;
            }
            int n = Math.min(stack.getCount(), stack.getMaxCount() - input.getCount());
            if (n > 0) {
                setStack(INPUT, stack.copyWithCount(input.getCount() + n));
                stack.decrementUnlessCreative(n, player);
            }
        }
        if (feed().isEmpty()) return;
        if (!roomFor(Grinding.forTable(feed()))) blocked(world, tray(), false);
        else if (!turn(world)) blocked(world, feed(), true);
    }

    private boolean roomFor(Grinding recipe) {
        var tray = tray();
        return recipe != null && (tray.isEmpty() || tray.getCount() < tray.getMaxCount()
                && ItemStack.areItemsAndComponentsEqual(tray, recipe.product().getDefaultStack()));
    }

    /** One quarter turn. Stop without spending any more material when the tray cannot accept it. */
    public boolean turn(ServerWorld world) {
        var state = getCachedState();
        var input = feed();
        var tray = tray();
        var recipe = Grinding.forTable(input);
        int n = 0;
        if (roomFor(recipe))
            n = Math.min(recipe.batches(input), recipe.product().getMaxCount() - tray.getCount());
        if (n > 0) {
            removeStack(INPUT, n * recipe.cost());
            setStack(TRAY, new ItemStack(recipe.product(), tray.getCount() + n));
            chips(world, tray(), false);
            world.playSound(null, pos, SoundEvents.BLOCK_GRINDSTONE_USE, SoundCategory.BLOCKS, .3f, .75f);
        }
        var next = n > 0 ? state.cycle(GrindingTable.PHASE) : state.with(GrindingTable.PHASE, 0);
        world.setBlockState(pos, next, Block.NOTIFY_LISTENERS);
        if (next.get(GrindingTable.PHASE) != 0) world.scheduleBlockTick(pos, state.getBlock(), 5);
        return n > 0;
    }

    // Inventory changes include hopper input / output without a matching change of handle angle.
    @Override public void markDirty() {
        super.markDirty();
        if (world instanceof ServerWorld server) server.getChunkManager().markForUpdate(pos);
    }

    @Override public BlockEntityUpdateS2CPacket toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup lookup) {
        return createNbt(lookup);
    }

    @Override protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(nbt, lookup);
        items.clear();
        Inventories.readNbt(nbt, items, lookup);
    }
    @Override protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(nbt, lookup);
        Inventories.writeNbt(nbt, items, lookup);
    }
}
