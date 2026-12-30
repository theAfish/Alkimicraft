package net.thenotfish.alkimicraft.glass;

import java.util.List;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.component.type.NbtComponent;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import static net.thenotfish.alkimicraft.glass.Glassworks.*;

public final class Blowpipe extends Item {
    Blowpipe(int uses) { super(new Settings().maxDamage(uses)); }

    static int stage(ItemStack stack) {
        return stack.getOrDefault(DataComponentTypes.CUSTOM_DATA, NbtComponent.DEFAULT).copyNbt().getInt("Gather");
    }

    static void setStage(ItemStack stack, World world, int stage) {
        NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> {
            if (stage == 0) {
                n.remove("Gather");
                n.remove("HotUntil");
            } else {
                n.putInt("Gather", stage);
                n.putLong("HotUntil", world.getTime() + 500);
            }
        });
    }

    @Override public TypedActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        var stack = player.getStackInHand(hand);
        int stage = stage(stack);
        if (stage < 1 || stage >= 3 || !isHot(world, stack)) return TypedActionResult.pass(stack);
        if (world instanceof ServerWorld server) {
            // A breath expands the bubble but does not reheat it.
            NbtComponent.set(DataComponentTypes.CUSTOM_DATA, stack, n -> n.putInt("Gather", stage + 1));
            server.playSound(null, player.getBlockPos(), SoundEvents.BLOCK_BUBBLE_COLUMN_BUBBLE_POP,
                    SoundCategory.PLAYERS, .6f, stage == 1 ? .95f : .65f);
            server.playSound(null, player.getBlockPos(), SoundEvents.ENTITY_PLAYER_BREATH,
                    SoundCategory.PLAYERS, .65f, 1.1f);
            player.getItemCooldownManager().set(this, 12);
        }
        return TypedActionResult.success(stack, world.isClient);
    }

    @Override public void appendTooltip(ItemStack stack, TooltipContext ctx, List<Text> lines, TooltipType type) {
        hint(lines, stage(stack) == 0 ? (this == IRON_BLOWPIPE ? "iron_blowpipe" : "clay_blowpipe")
                : stage(stack) == 3 ? "shaped" : "blow");
    }
}
