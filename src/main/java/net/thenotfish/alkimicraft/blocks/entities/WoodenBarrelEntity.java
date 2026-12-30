package net.thenotfish.alkimicraft.blocks.entities;

import net.minecraft.block.BlockState;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventories;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.network.listener.ClientPlayPacketListener;
import net.minecraft.network.packet.Packet;
import net.minecraft.network.packet.s2c.play.BlockEntityUpdateS2CPacket;
import net.minecraft.recipe.input.CraftingRecipeInput;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.PropertyDelegate;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.blocks.AbstractWoodenBarrel;
import net.thenotfish.alkimicraft.blocks.LeveledBarrel;
import net.thenotfish.alkimicraft.init.BlockEntityInit;
import net.thenotfish.alkimicraft.init.RecipeInit;
import net.thenotfish.alkimicraft.recipes.MixingRecipe;
import net.thenotfish.alkimicraft.screen.WoodenBarrelScreenHandler;
import org.jetbrains.annotations.Nullable;

public class WoodenBarrelEntity extends BlockEntity implements NamedScreenHandlerFactory, ImplementedInventory {
    private final DefaultedList<ItemStack> inventory = DefaultedList.ofSize(5, ItemStack.EMPTY);
    int mixingTime = 0;
    int maxTime = 40;
    protected final PropertyDelegate propertyDelegate;

    public WoodenBarrelEntity(BlockPos pos, BlockState state) {
        super(BlockEntityInit.WOODEN_BARREL_ENTITY, pos, state);

        this.propertyDelegate = new PropertyDelegate() {
            public int get(int index) {
                return switch (index) {
                    case 0 -> WoodenBarrelEntity.this.mixingTime;
                    case 1 -> WoodenBarrelEntity.this.maxTime;
                    default -> 0;
                };
            }

            public void set(int index, int value) {
                switch (index) {
                    case 0 -> WoodenBarrelEntity.this.mixingTime = value;
                    case 1 -> WoodenBarrelEntity.this.maxTime = value;
                }

            }

            public int size() {
                return 2;
            }
        };
    }

    @Override
    public DefaultedList<ItemStack> getItems() {
        return inventory;
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable(getCachedState().getBlock().getTranslationKey());
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory playerInventory, PlayerEntity player) {
        //We provide *this* to the screenHandler as our class Implements Inventory
        //Only the Server has the Inventory at the start, this will be synced to the client in the ScreenHandler
        return new WoodenBarrelScreenHandler(syncId, playerInventory, this, this.propertyDelegate);
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return Inventory.canPlayerUse(this, player);
    }

    @Override
    public void readNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.readNbt(nbt, registries);
        Inventories.readNbt(nbt, this.inventory, registries);
        rainUnits = Math.clamp(nbt.getInt("wetSteps"), 0, 2) * 100
                + Math.clamp(nbt.getInt("drizzle"), 0, 99);
        this.mixingTime = nbt.getShort("MixingTime");
        this.maxTime = nbt.contains("MaxTime") ? Math.max(1, nbt.getShort("MaxTime")) : 40;
    }

    @Override
    public void writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        super.writeNbt(nbt, registries);
        Inventories.writeNbt(nbt, this.inventory, registries);
        nbt.putInt("wetSteps", rainUnits / 100);
        nbt.putInt("drizzle", rainUnits % 100);
        nbt.putShort("MixingTime", (short)this.mixingTime);
        nbt.putShort("MaxTime", (short)this.maxTime);
//        return nbt;
    }

    // Hundredths preserve old wetSteps saves. Three full observations per level.
    private int rainUnits;

    public int progressPercent() {
        return rainUnits / 3;
    }

    public boolean catchRain(float intensity) {
        rainUnits += Math.round(100 * Math.clamp(intensity / .15f, 0f, 1f));
        markDirty();
        if (rainUnits < 300) return false;
        rainUnits -= 300;
        return true;
    }

    public static void tick(World world, BlockPos pos, BlockState state, WoodenBarrelEntity barrel) {
        if (!state.isOf(BlockInit.WOODEN_BARREL_WATER)) return;
        var input = CraftingRecipeInput.create(2, 2, barrel.inventory.subList(0, 4));
        var match = world.getRecipeManager().getFirstMatch(RecipeInit.MIXING_RECIPE, input, world);
        MixingRecipe recipe = match.map(net.minecraft.recipe.RecipeEntry::value).orElse(null);
        if (recipe == null || AbstractWoodenBarrel.getLevel(state) < recipe.level()
                || !barrel.canAccept(recipe.result())) {
            if (barrel.mixingTime != 0) {
                barrel.mixingTime = 0;
                barrel.markDirty();
            }
            return;
        }
        if (barrel.maxTime != recipe.duration()) {
            barrel.maxTime = recipe.duration();
            barrel.mixingTime = 0;
        }
        if (++barrel.mixingTime >= barrel.maxTime) {
            ItemStack output = barrel.inventory.get(4);
            if (output.isEmpty()) barrel.inventory.set(4, recipe.craft(input, world.getRegistryManager()));
            else output.increment(recipe.result().getCount());
            for (int i = 0; i < 4; i++) {
                barrel.inventory.get(i).decrement(1);
            }
            barrel.mixingTime = 0;
            LeveledBarrel.decrementFluidLevel(state, world, pos, recipe.level());
        }
        barrel.markDirty();
    }

    private boolean canAccept(ItemStack result) {
        ItemStack output = inventory.get(4);
        return output.isEmpty() || (ItemStack.areItemsAndComponentsEqual(output, result)
                && output.getCount() + result.getCount() <= output.getMaxCount());
    }

    @Override
    public boolean isValid(int slot, ItemStack stack) {
        return slot >= 0 && slot < 4;
    }

    @Nullable
    @Override
    public Packet<ClientPlayPacketListener> toUpdatePacket() {
        return BlockEntityUpdateS2CPacket.create(this);
    }

    @Override
    public NbtCompound toInitialChunkDataNbt(RegistryWrapper.WrapperLookup registries) {
        return createNbt(registries);
    }
}
