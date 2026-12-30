package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import net.minecraft.block.BlockState;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.state.property.IntProperty;

public final class StickRack extends BranchRack {
    public static final IntProperty STICKS = IntProperty.of("sticks", 0, 16);
    private static final MapCodec<StickRack> CODEC = createCodec(StickRack::new);

    public StickRack() { this(rackSettings()); }
    private StickRack(Settings settings) { super(settings, 12, 2); }
    @Override protected MapCodec<StickRack> getCodec() { return CODEC; }
    @Override IntProperty count() { return STICKS; }
    @Override Item input() { return Items.STICK; }
    @Override Item output(BlockState state) { return Items.STICK; }
    @Override BlockState change(BlockState state, int amount) { return state.with(STICKS, amount); }
}
