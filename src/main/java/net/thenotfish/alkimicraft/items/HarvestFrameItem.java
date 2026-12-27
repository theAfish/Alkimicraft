package net.thenotfish.alkimicraft.items;

import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityWorldChangeEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.blocks.HarvestFrame;
import net.thenotfish.alkimicraft.blocks.entities.HarvestFrameEntity;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.world.LoadedChunks;
import org.jetbrains.annotations.Nullable;

import static net.minecraft.state.property.Properties.HORIZONTAL_FACING;

/** A temporary selection belongs to the builder, never to a stack or the saved frame. */
public final class HarvestFrameItem extends BlockItem {
    private static final AttachmentType<BlockPos> FIRST = AttachmentRegistry.create(
            AlkimiCraft.id("first_frame"), b -> b.syncWith(BlockPos.PACKET_CODEC, AttachmentSyncPredicate.targetOnly()));

    public HarvestFrameItem() { super(BlockInit.HARVEST_FRAME, new Settings()); }

    public static void init() {
        ServerEntityWorldChangeEvents.AFTER_PLAYER_CHANGE_WORLD.register((player, from, to) -> player.removeAttached(FIRST));
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (var player : server.getPlayerManager().getPlayerList()) {
                var pos = player.getAttached(FIRST);
                if (pos != null && (!player.isHolding(ItemInit.HARVEST_FRAME) || !player.isAlive()
                        || !player.getPos().isInRange(pos.toCenterPos(), HarvestFrame.MAX_PLANTS + 8)
                        || !available(player, pos))) player.removeAttached(FIRST);
            }
        });
    }

    private static boolean available(PlayerEntity player, BlockPos pos) {
        var world = player.getWorld();
        return !player.isSpectator() && player.canModifyBlocks() && world.canPlayerModifyAt(player, pos)
                && LoadedChunks.contains(world, pos) && world.getBlockEntity(pos) instanceof HarvestFrameEntity frame
                && !frame.busy() && HarvestFrame.span(world, pos, frame.getCachedState().get(HORIZONTAL_FACING)) == 0;
    }

    @Nullable public static BlockPos first(PlayerEntity player) {
        var pos = player.getAttached(FIRST);
        return pos != null && available(player, pos) ? pos : null;
    }

    @Override public ActionResult useOnBlock(ItemUsageContext ctx) {
        var player = ctx.getPlayer();
        var world = ctx.getWorld();
        var pos = ctx.getBlockPos();
        if (player == null) return super.useOnBlock(ctx);
        if (player.isSneaking() && first(player) != null) {
            if (!world.isClient) player.removeAttached(FIRST);
            return ActionResult.success(world.isClient);
        }
        if (world.getBlockState(pos).isOf(getBlock())) {
            if (!available(player, pos)) return ActionResult.FAIL;
            if (!world.isClient) player.setAttached(FIRST, pos.toImmutable());
            return ActionResult.success(world.isClient);
        }
        return super.useOnBlock(ctx);
    }

    /** Shared by placement and the client preview. Test both footprints before turning a frame. */
    @Override @Nullable public BlockState getPlacementState(ItemPlacementContext ctx) {
        var player = ctx.getPlayer();
        var start = player == null ? null : first(player);
        if (start == null) return super.getPlacementState(ctx);
        var world = ctx.getWorld();
        var end = ctx.getBlockPos();
        int length = start.getManhattanDistance(end);
        if (start.getY() != end.getY() || length < 2 || length > HarvestFrame.MAX_PLANTS + 1
                || !world.getFluidState(end).isEmpty() || !world.canPlayerModifyAt(player, end)) return null;
        var dir = Direction.fromVector(Integer.compare(end.getX(), start.getX()), 0,
                Integer.compare(end.getZ(), start.getZ()));
        if (dir == null) return null;
        for (int i = 1; i < length; i++) {
            var p = start.offset(dir, i);
            if (!LoadedChunks.contains(world, p) || !HarvestFrame.canCross(world.getBlockState(p))) return null;
        }
        var old = world.getBlockState(start);
        if (old.get(HORIZONTAL_FACING).getAxis() != dir.getAxis()
                && !world.canPlace(old.with(HORIZONTAL_FACING, dir), start, ShapeContext.of(player))) return null;
        var state = getBlock().getDefaultState().with(HORIZONTAL_FACING, dir.getOpposite());
        return canPlace(ctx, state) ? state : null;
    }

    @Override public ActionResult place(ItemPlacementContext ctx) {
        var player = ctx.getPlayer();
        var world = ctx.getWorld();
        var start = player == null ? null : first(player);
        var result = super.place(ctx);
        if (!result.isAccepted() || player == null || world.isClient) return result;
        var end = ctx.getBlockPos();
        if (start == null) {
            if (available(player, end)) player.setAttached(FIRST, end.toImmutable());
        } else {
            player.removeAttached(FIRST);
            var state = world.getBlockState(end);
            var old = world.getBlockState(start);
            if (state.isOf(getBlock()) && old.isOf(getBlock())) {
                var dir = state.get(HORIZONTAL_FACING).getOpposite();
                world.setBlockState(start, old.with(HORIZONTAL_FACING, dir), Block.NOTIFY_ALL);
                world.playSound(null, end, SoundEvents.BLOCK_TRIPWIRE_ATTACH, SoundCategory.BLOCKS, .8f, 1.1f);
            }
        }
        return result;
    }
}
