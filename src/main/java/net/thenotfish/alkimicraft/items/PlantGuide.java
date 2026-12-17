package net.thenotfish.alkimicraft.items;

import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.Registries;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.ItemInit;

public final class PlantGuide extends Item {
    public static final int CAPACITY = 10;

    public PlantGuide() {
        super(new Settings().maxCount(1));
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        if (world.isClient()) {
            net.thenotfish.alkimicraft.client.gui.GuideBookScreen.open(hand);
        }
        return TypedActionResult.success(player.getStackInHand(hand), world.isClient());
    }

    // Stable keys keep existing books intact when the catalogue is reordered.
    private static String key(Item seed) {
        return "stock/" + Registries.ITEM.getId(seed);
    }

    public static int remaining(ItemStack guide, Item seed) {
        var data = guide.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt();
        String key = key(seed);
        return data.contains(key) ? Math.clamp(data.getInt(key), 0, CAPACITY) : CAPACITY;
    }

    public record Take(boolean offHand, int index, boolean all) implements CustomPayload {
        public static final Id<Take> ID = new Id<>(AlkimiCraft.id("take_seed"));
        public static final PacketCodec<RegistryByteBuf, Take> CODEC = PacketCodec.tuple(
                PacketCodecs.BOOL, Take::offHand, PacketCodecs.VAR_INT, Take::index,
                PacketCodecs.BOOL, Take::all, Take::new);

        @Override public Id<Take> getId() { return ID; }

        public void apply(PlayerEntity player) {
            if (!player.isAlive() || player.isSpectator() || index < 0 || index >= ItemInit.SEEDS.size()) return;
            ItemStack guide = player.getStackInHand(offHand ? Hand.OFF_HAND : Hand.MAIN_HAND);
            if (!guide.isOf(ItemInit.PLANT_GUIDE)) return;
            Item seed = ItemInit.SEEDS.get(index);
            int stock = remaining(guide, seed);
            if (stock == 0) return;
            ItemStack batch = new ItemStack(seed, all ? stock : 1);
            if (player.getInventory().getEmptySlot() < 0 && player.getInventory().getOccupiedSlotWithRoomForStack(batch) < 0) {
                player.sendMessage(net.minecraft.text.Text.translatable("guide.alkimicraft.full"), true);
                return;
            }
            int requested = batch.getCount();
            player.getInventory().insertStack(batch);
            int taken = requested - batch.getCount();
            if (taken == 0) {
                player.sendMessage(net.minecraft.text.Text.translatable("guide.alkimicraft.full"), true);
                return;
            }
            NbtComponent.set(DataComponentTypes.CUSTOM_DATA, guide, data -> data.putInt(key(seed), stock - taken));
            player.currentScreenHandler.sendContentUpdates();
        }
    }

    public static void init() {
        PayloadTypeRegistry.playC2S().register(Take.ID, Take.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(Take.ID, (packet, context) -> packet.apply(context.player()));
    }
}
