package net.thenotfish.alkimicraft.blocks.entities;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventories;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.recipe.input.SingleStackRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.sound.*;
import net.minecraft.util.*;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.PressBlock;
import net.thenotfish.alkimicraft.init.BlockEntityInit;
import net.thenotfish.alkimicraft.init.RecipeInit;
import net.thenotfish.alkimicraft.items.DewBowl;
import net.thenotfish.alkimicraft.recipes.PressRecipe;

public final class PressEntity extends BlockEntity {
    private static final Identifier GREYWATER = AlkimiCraft.id("greywater");
    private static final int CUP = 0, INPUT = 1, OUTPUT = 2;
    private final DefaultedList<ItemStack> slots = DefaultedList.ofSize(3, ItemStack.EMPTY);

    public PressEntity(BlockPos pos, BlockState state) { super(BlockEntityInit.PRESS, pos, state); }

    private PressRecipe match(ItemStack stack) {
        var cup = slots.get(CUP);
        if (stack.isEmpty() || cup.isEmpty()) return null;
        var found = world.getRecipeManager().getFirstMatch(RecipeInit.PRESS, new SingleStackRecipeInput(stack), world);
        if (found.isEmpty()) return null;
        var recipe = found.get().value();
        // Both supported vessels take one barrel level. Reject unknown fluids and overfill.
        if (!recipe.liquid().equals(GREYWATER)
                || DewBowl.amount(cup) + recipe.units() > DewBowl.CAPACITY) return null;
        var out = slots.get(OUTPUT);
        var result = recipe.residue();
        if (!out.isEmpty() && !ItemStack.areItemsAndComponentsEqual(out, result)) return null;
        return out.getCount() + result.getCount() <= result.getMaxCount() ? recipe : null;
    }

    public void use(PlayerEntity player, Hand hand, boolean bottom) {
        var held = player.getStackInHand(hand);
        if (held.isEmpty()) {
            int slot = bottom ? CUP : !slots.get(INPUT).isEmpty() ? INPUT : OUTPUT;
            if (slots.get(slot).isEmpty() || (slot == CUP && !slots.get(INPUT).isEmpty())) return;
            player.setStackInHand(hand, slots.set(slot, ItemStack.EMPTY));
        } else {
            int slot = DewBowl.accepts(held) ? CUP : INPUT;
            if (!slots.get(slot).isEmpty() || (slot == INPUT && match(held) == null)) return;
            slots.set(slot, held.copyWithCount(1));
            player.setStackInHand(hand, held.copyWithCount(held.getCount() - 1));
            if (slot == INPUT) world.scheduleBlockTick(pos, getCachedState().getBlock(), 12);
        }
        update(SoundEvents.BLOCK_WOOD_PLACE);
    }

    // Recheck the recipe after reload. An unmatched input stays available for withdrawal.
    public void finish() {
        var recipe = match(slots.get(INPUT));
        if (recipe == null) return;
        var cup = slots.get(CUP);
        var residue = recipe.residue().copy();
        residue.increment(slots.get(OUTPUT).getCount());
        slots.set(CUP, DewBowl.withAmount(cup, DewBowl.amount(cup) + recipe.units()));
        slots.set(OUTPUT, residue);
        slots.set(INPUT, ItemStack.EMPTY);
        update(SoundEvents.BLOCK_PISTON_CONTRACT);
    }

    private static int fillStage(int amount) {
        if (amount == 0) return 0;
        if (amount < DewBowl.CAPACITY / 2) return 1;
        return amount < DewBowl.CAPACITY ? 2 : 3;
    }

    private void update(SoundEvent sound) {
        markDirty();
        var cup = slots.get(CUP);
        world.setBlockState(pos, getCachedState()
                .with(PressBlock.VESSEL, cup.isEmpty() ? 0 : DewBowl.isBottle(cup) ? 2 : 1)
                .with(PressBlock.FILL, fillStage(DewBowl.amount(cup)))
                .with(PressBlock.LOADED, !slots.get(INPUT).isEmpty())
                .with(PressBlock.OUTPUT, !slots.get(OUTPUT).isEmpty()));
        world.playSound(null, pos, sound, SoundCategory.BLOCKS, .45f, 1.2f);
    }

    public void scatter() {
        ItemScatterer.spawn(world, pos, slots);
        slots.clear();
    }

    @Override protected void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.readNbt(nbt, lookup);
        slots.clear();
        Inventories.readNbt(nbt, slots, lookup);
    }
    @Override protected void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup lookup) {
        super.writeNbt(nbt, lookup);
        Inventories.writeNbt(nbt, slots, lookup);
    }
}
