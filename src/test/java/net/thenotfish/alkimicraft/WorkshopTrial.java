package net.thenotfish.alkimicraft;

import java.util.Set;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.thenotfish.alkimicraft.blocks.DustNet;
import net.thenotfish.alkimicraft.blocks.HarvestFrame;
import net.thenotfish.alkimicraft.blocks.PlumeDew;
import net.thenotfish.alkimicraft.blocks.entities.GrindingTableEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.items.HarvestFrameItem;
import org.slf4j.LoggerFactory;

/** Check the server-driven, moving cutter from a real client in the isolated preview world. */
final class WorkshopTrial {
    // Keep clear of the press plot, where dismantling the second press drops its dry residue.
    private static final BlockPos END = new BlockPos(26, 210, 26);
    private static final org.slf4j.Logger LOGGER = LoggerFactory.getLogger(WorkshopTrial.class);

    private static void plant(ServerPlayerEntity player) {
        var world = player.getServerWorld();
        player.getInventory().clear();
        for (int x = -12; x <= 6; x++) for (int z = -7; z <= 10; z++) {
            var p = END.add(x, 0, z);
            world.removeBlock(p.up(), false);
            world.removeBlock(p, false);
            world.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
            boolean bed = x >= -5 && x <= 0 && z == 0;
            world.setBlockState(p.down(), (bed ? Blocks.SAND : BlockInit.LOAMY_SAND).getDefaultState());
        }
        player.getInventory().selectedSlot = 0;
        player.setStackInHand(Hand.MAIN_HAND, new ItemStack(ItemInit.HARVEST_FRAME, 2));
        player.getInventory().setStack(1, ItemInit.DUST_NET.getDefaultStack());
        for (int i = 1; i <= 4; i++) {
            world.setBlockState(END.west(i), BlockInit.PLUMEGRASS.getDefaultState()
                    .with(Properties.AGE_3, 3).with(PlumeDew.BEADS, i <= 2 ? 6 : 0));
        }
        for (int i = 0; i <= 4; i++) world.setBlockState(END.west(i).south(4),
                BlockInit.DUST_NET.getDefaultState().with(Properties.HORIZONTAL_AXIS, Direction.Axis.Z).with(DustNet.DUST, i));
        for (int i = 1; i <= 3; i++) world.setBlockState(END.west(i).south(4).up(),
                BlockInit.DUST_NET.getDefaultState().with(Properties.HORIZONTAL_AXIS, Direction.Axis.Z).with(DustNet.DUST, 3 - i));
        world.setBlockState(END.west(6).north(), BlockInit.STONE_MORTAR.getDefaultState());
        world.setBlockState(END.west(7).north(), BlockInit.GRINDING_TABLE.getDefaultState());
        var table = (GrindingTableEntity) world.getBlockEntity(END.west(7).north());
        table.setStack(0, new ItemStack(ItemInit.PEBBLE, 3));
        table.setStack(1, new ItemStack(Items.GRAVEL, 16));
        player.teleport(world, 26.35, 210, 22.65, Set.of(), 0, 23);
    }

    private static void aim(MinecraftClient client, Vec3d point) {
        var d = point.subtract(client.player.getEyePos());
        client.player.setYaw((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        client.player.setPitch((float) Math.toDegrees(Math.atan2(-d.y, d.horizontalLength())));
    }

    private static void place(MinecraftClient client, BlockPos target) {
        if (!(client.crosshairTarget instanceof BlockHitResult hit) || !target.down().equals(hit.getBlockPos())
                || hit.getSide() != Direction.UP
                || !client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit).isAccepted())
            throw new AssertionError("Failed to place " + target + " looking at " + client.crosshairTarget);
    }

    private static void move(MinecraftClient client, double x, float yaw) {
        var server = client.getServer();
        var id = client.player.getUuid();
        server.execute(() -> {
            var player = server.getPlayerManager().getPlayer(id);
            player.teleport(player.getServerWorld(), x, 210, 22.65, Set.of(), yaw, 13);
        });
    }

    static boolean run(MinecraftClient client, int tick) {
        if (tick == 0) {
            client.options.hudHidden = false;
            client.player.getInventory().selectedSlot = 0;
            var server = client.getServer();
            var id = client.player.getUuid();
            server.execute(() -> plant(server.getPlayerManager().getPlayer(id)));
        }
        if (tick == 14) aim(client, Vec3d.ofBottomCenter(END));
        if (tick == 20) place(client, END);
        if (tick == 28) {
            if (!END.equals(HarvestFrameItem.first(client.player))) throw new AssertionError("First end did not sync");
            move(client, 20.3, -16);
        }
        if (tick == 36) aim(client, Vec3d.ofBottomCenter(END.west(5).north()));
        if (tick == 44) aim(client, Vec3d.ofBottomCenter(END.west(5)));
        if (tick == 54) place(client, END.west(5));
        if (tick == 62) {
            if (HarvestFrame.span(client.world, END, Direction.WEST) != 5
                    || !client.player.getMainHandStack().isEmpty() || HarvestFrameItem.first(client.player) != null)
                throw new AssertionError("Frame pair not connected");
            client.options.hudHidden = true;
            move(client, 26.35, 32);
        }
        if (tick == 84) {
            if (client.player.getInventory().count(ItemInit.PLUME_FIBER) != 0)
                throw new AssertionError("Previous plot contaminated cutting trial");
            var hit = new BlockHitResult(END.toCenterPos().add(0, .3, -.12), Direction.NORTH, END, false);
            client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, hit);
        }
        var name = switch (tick) {
            case 40 -> "alignment";
            case 50 -> "link";
            case 78 -> "rig";
            case 92 -> "cutting";
            case 113 -> "stubble";
            case 139 -> "mortar";
            case 157 -> "stack";
            case 170 -> "nets";
            default -> null;
        };
        if (name != null) {
            ScreenshotRecorder.saveScreenshot(client.runDirectory, name + ".png", client.getFramebuffer(),
                    msg -> LOGGER.info(msg.getString()));
        }
        if (tick == 118) {
            var inv = client.player.getInventory();
            if (inv.count(ItemInit.WET_PLUME_FIBER) != 2 || inv.count(ItemInit.PLUME_FIBER) != 2)
                throw new AssertionError("Frame yield " + inv.count(ItemInit.WET_PLUME_FIBER) + "/" + inv.count(ItemInit.PLUME_FIBER));
            for (int i = 1; i <= 4; i++)
                if (client.world.getBlockState(END.west(i)).get(Properties.AGE_3) != 2)
                    throw new AssertionError("Cutting frame left wrong stem " + i);
            LOGGER.info("FRAME_PASS client placed and linked both ends, pulled a row, four standing stems, two dry and two wet tufts");
            client.player.getInventory().selectedSlot = 8;
            client.options.hudHidden = false;
            move(client, 20.3, 0);
        }
        var net = END.south(4).up();
        if (tick == 127) aim(client, END.west(6).north().toCenterPos().add(0, -.25, 0));
        if (tick == 142) {
            if (!(client.world.getBlockEntity(END.west(7).north()) instanceof GrindingTableEntity table)
                    || table.getStack(0).getCount() != 3 || table.getStack(1).getCount() != 16)
                throw new AssertionError("Grinder contents did not sync");
            client.player.getInventory().selectedSlot = 1;
            var server = client.getServer();
            var id = client.player.getUuid();
            server.execute(() -> {
                var player = server.getPlayerManager().getPlayer(id);
                player.teleport(player.getServerWorld(), 27.3, 210, 27.5, Set.of(), 15, 12);
            });
        }
        if (tick == 151) aim(client, Vec3d.ofBottomCenter(net));
        if (tick == 161) place(client, net);
        if (tick == 165) {
            client.options.hudHidden = true;
            client.player.setYaw(38);
        }
        if (tick == 173) {
            if (!client.world.getBlockState(net).isOf(BlockInit.DUST_NET)
                    || !client.player.getMainHandStack().isEmpty()) throw new AssertionError("Net failed to stack");
            LOGGER.info("WORKSHOP_PASS client received the grinder contents and stacked the net");
        }
        return tick >= 175;
    }
}
