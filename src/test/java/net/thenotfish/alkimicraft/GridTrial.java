package net.thenotfish.alkimicraft;

import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.item.*;
import net.minecraft.screen.CraftingScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.state.property.Properties;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.*;
import net.thenotfish.alkimicraft.blocks.*;
import net.thenotfish.alkimicraft.init.*;
import org.slf4j.LoggerFactory;

/** Isolated client, survival controls. Aim through the open grid at its soil. */
final class GridTrial {
    private static final BlockPos FIRST = new BlockPos(6, 210, 13);
    private static final BlockPos FIRE = new BlockPos(8, 210, 12);
    private static final Item[] SEEDS = {ItemInit.EMBERBUD, ItemInit.CINDERMOSS,
            ItemInit.ARTEMISIA_ARENARIA_SEEDS, ItemInit.PLUMEGRASS};
    private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("GridTrial");

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static void setup(ServerPlayerEntity player) {
        var w = player.getServerWorld();
        var inv = player.getInventory();
        inv.clear();
        var table = FIRST.west(4);
        w.setBlockState(table, Blocks.CRAFTING_TABLE.getDefaultState());
        var menu = new CraftingScreenHandler(0, inv, ScreenHandlerContext.create(w, table));
        for (int slot : new int[]{5,6,8,9}) menu.getSlot(slot).setStack(Items.STICK.getDefaultStack());
        check(menu.getSlot(0).getStack().isOf(ItemInit.BRUSH_BARRIER), "Workbench grid conflict");
        menu.getSlot(5).setStack(ItemStack.EMPTY);
        menu.getSlot(9).setStack(ItemStack.EMPTY);
        check(menu.getSlot(0).getStack().isOf(ItemInit.FIRE_PLOUGH), "Workbench plough conflict");
        var tool = menu.getSlot(0).takeStack(1);
        menu.getSlot(0).onTakeItem(player, tool);
        check(menu.getSlot(6).getStack().isEmpty() && menu.getSlot(8).getStack().isEmpty(), "Tool payment");
        LOG.info("TABLE_PASS square grid, diagonal plough");
        for (int x = 2; x <= 13; x++) for (int z = 9; z <= 16; z++) {
            var p = new BlockPos(x, 210, z);
            w.removeBlock(p, false);
            w.setBlockState(p.down(2), Blocks.STONE.getDefaultState());
            w.setBlockState(p.down(), (x < 8 || z != 13 ? BlockInit.ASH_BLOCK : Blocks.SAND).getDefaultState());
            if (z == 10) w.setBlockState(p, Blocks.STONE.getDefaultState());
        }
        for (int i = 0; i < 4; i++) inv.setStack(i, SEEDS[i].getDefaultStack());
        inv.setStack(4, new ItemStack(Items.STICK, 4));
        inv.setStack(5, tool);
        inv.setStack(6, new ItemStack(ItemInit.BRUSH_BARRIER, 4));
        player.teleport(w, 8, 211, 10.5, java.util.Set.of(), 0, 39);
    }

    private static void aim(MinecraftClient c, Vec3d point) {
        var d = point.subtract(c.player.getEyePos());
        c.player.setYaw((float)Math.toDegrees(Math.atan2(-d.x, d.z)));
        c.player.setPitch((float)Math.toDegrees(Math.atan2(-d.y, d.horizontalLength())));
    }

    private static void shot(MinecraftClient c, String name) {
        ScreenshotRecorder.saveScreenshot(c.runDirectory, name + ".png", c.getFramebuffer(), msg -> LOG.info(msg.getString()));
    }

    static boolean run(MinecraftClient c, int t) {
        var server = c.getServer();
        var id = c.player.getUuid();
        var inv = c.player.getInventory();
        if (t == 0) {
            c.options.hudHidden = true;
            server.execute(() -> setup(server.getPlayerManager().getPlayer(id)));
        }
        if (t >= 20 && t < 116) {
            int index = (t - 20) / 12, stage = (t - 20) % 12;
            var site = FIRST.east(index % 4);
            if (stage == 0) {
                inv.selectedSlot = index < 4 ? 6 : index - 4;
                aim(c, Vec3d.ofBottomCenter(site));
            }
            if (stage == 4) {
                check(c.crosshairTarget instanceof BlockHitResult hit && hit.getBlockPos().equals(site.down()),
                        "Aim missed soil " + index + " " + c.crosshairTarget);
                c.options.useKey.setPressed(true);
            }
            if (stage == 6) c.options.useKey.setPressed(false);
            if (stage == 11) {
                var state = c.world.getBlockState(site);
                check(index < 4 ? state == BlockInit.BRUSH_BARRIER.getDefaultState()
                        : state.isOf(((BlockItem) SEEDS[index - 4]).getBlock()) && BrushBarrier.planted(state)
                        && inv.getStack(index - 4).isEmpty(), "Grid interaction " + index + " got " + state);
            }
        }
        if (t == 116) {
            LOG.info("GRID_SEED_PASS 4 player-placed frames, 4 right-click sowings");
            c.player.setYaw(0);
            c.player.setPitch(38);
            server.execute(() -> {
                var w = server.getWorld(AlkimiCraft.WORLD_KEY);
                // Advance selected growth calls for a readable layout, never replace the plants.
                for (int i = 0; i < 4; i++) {
                    var p = FIRST.east(i);
                    for (int step = 0; step < 100; step++) {
                        var plant = w.getBlockState(p);
                        if (plant.get(i == 2 ? Properties.AGE_7 : Properties.AGE_3) >= (i == 2 ? 6 : 3)) break;
                        if (i == 2) plant.randomTick(w, p, w.random);
                        else plant.scheduledTick(w, p, w.random);
                    }
                    LOG.info("GRID_STAGE {}", w.getBlockState(p));
                }
            });
        }
        if (t == 136) shot(c, "planted-grid");
        if (t == 140) {
            inv.selectedSlot = 4;
            c.options.sneakKey.setPressed(true);
        }
        if (t >= 146 && t <= 201) {
            int stage = (t - 146) % 14;
            int number = (t - 146) / 14 + 1;
            if (stage == 0) aim(c, Vec3d.ofBottomCenter(FIRE));
            if (stage == 4) c.options.useKey.setPressed(true);
            if (stage == 6) c.options.useKey.setPressed(false);
            if (stage == 12) {
                var pile = c.world.getBlockState(FIRE);
                check(pile.isOf(BlockInit.KINDLING) && pile.get(Kindling.STICKS) == number
                        && inv.getStack(4).getCount() == 4 - number, "Stick " + number + " got " + pile);
                if (number == 2) shot(c, "two-sticks");
            }
        }
        if (t == 203) {
            c.options.sneakKey.setPressed(false);
            inv.selectedSlot = 5;
        }
        if (t == 210) aim(c, Vec3d.ofBottomCenter(FIRE).add(0, .15, 0));
        if (t == 216) shot(c, "kindling");
        if (t == 219) c.options.useKey.setPressed(true);
        if (t == 221) c.options.useKey.setPressed(false);
        if (t == 238) {
            var fire = c.world.getBlockState(FIRE);
            check(fire.isOf(BlockInit.TIPI_FIRE) && fire.get(Properties.LIT) && inv.getStack(5).isEmpty(),
                    "Ignition failed " + fire);
            shot(c, "tipi-fire");
            LOG.info("IGNITION_PASS 4 sticks + one plough -> lit tipi");
        }
        if (t == 242) aim(c, Vec3d.ofBottomCenter(FIRST.east()).add(0, .04, 0));
        if (t == 249 || t == 270) c.options.useKey.setPressed(true);
        if (t == 251 || t == 272) c.options.useKey.setPressed(false);
        if (t == 257) {
            check(c.world.getBlockState(FIRST.east()) == BlockInit.BRUSH_BARRIER.getDefaultState()
                    && c.world.getBlockState(FIRST.east().down()).isOf(Blocks.SAND), "Moss harvest lost grid or sand");
            c.options.sneakKey.setPressed(true);
        }
        if (t == 264) aim(c, Vec3d.ofBottomCenter(FIRST).add(0, .1875, -.43));
        if (t == 280) {
            c.options.sneakKey.setPressed(false);
            check(c.world.getBlockState(FIRST).isOf(BlockInit.EMBERBUD)
                    && !BrushBarrier.planted(c.world.getBlockState(FIRST))
                    && inv.count(ItemInit.BRUSH_BARRIER) == 1, "Frame removal failed");
            LOG.info("GRID_RECOVERY_PASS moss left frame and sand, rim returned one grid and kept bud");
        }
        return t >= 285;
    }
}
