package net.thenotfish.alkimicraft.blocks.entities;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.text.Text;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.init.BlockEntityInit;
import net.thenotfish.alkimicraft.screen.MicroscopeScreenHandler;
import org.jetbrains.annotations.Nullable;

public class MicroscopeEntity extends BlockEntity implements NamedScreenHandlerFactory, ImplementedInventory{

    public MicroscopeEntity(BlockPos blockPos, BlockState blockState) {
        super(BlockEntityInit.MICROSCOPE_ENTITY, blockPos, blockState);
    }

    @Override
    public DefaultedList<ItemStack> getItems() {
        return DefaultedList.of();
    }

    @Override
    public boolean canPlayerUse(PlayerEntity player) {
        return net.minecraft.inventory.Inventory.canPlayerUse(this, player);
    }

    @Override
    public Text getDisplayName() {
        return Text.translatable(getCachedState().getBlock().getTranslationKey());
    }

    @Nullable
    @Override
    public ScreenHandler createMenu(int i, PlayerInventory playerInventory, PlayerEntity playerEntity) {
        return new MicroscopeScreenHandler(i, playerInventory, this);
    }
}
