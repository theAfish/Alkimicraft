package net.thenotfish.alkimicraft.blocks.entities;

import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.thenotfish.alkimicraft.blocks.HarvestFrame;
import net.thenotfish.alkimicraft.init.BlockEntityInit;
import net.thenotfish.alkimicraft.init.BlockInit;

/** Only the pulling end schedules ticks. Unloading a frame cancels the stroke. */
public final class HarvestFrameEntity extends BlockEntity {
    public static final int TICKS_PER_BLOCK = 3;
    private static final int PULL = 1;
    private PlayerEntity operator;
    private int span, remaining;
    private long started = -100;

    public HarvestFrameEntity(BlockPos pos, BlockState state) {
        super(BlockEntityInit.HARVEST_FRAME, pos, state);
    }

    public boolean busy() { return operator != null; }

    public void pull(ServerWorld world, PlayerEntity player, int length) {
        operator = player;
        span = length;
        remaining = length - 1;
        world.addSyncedBlockEvent(pos, BlockInit.HARVEST_FRAME, PULL, length);
        world.scheduleBlockTick(pos, BlockInit.HARVEST_FRAME, TICKS_PER_BLOCK);
    }

    public void advance(ServerWorld world) {
        if (!busy()) return;
        var dir = getCachedState().get(Properties.HORIZONTAL_FACING);
        if (operator.getWorld() != world || !operator.isAlive() || operator.isSpectator()
                || !operator.canModifyBlocks() || !operator.getPos().isInRange(pos.toCenterPos(), 8)
                || !world.canPlayerModifyAt(operator, pos) || HarvestFrame.span(world, pos, dir) != span) {
            operator = null;
            return;
        }
        var p = pos.offset(dir, remaining);
        if (HarvestFrame.cut(world, p, operator)) {
            world.playSound(null, p, SoundEvents.ENTITY_SHEEP_SHEAR, SoundCategory.BLOCKS, .5f, 1.15f);
        }
        if (--remaining > 0) world.scheduleBlockTick(pos, BlockInit.HARVEST_FRAME, TICKS_PER_BLOCK);
        else {
            world.playSound(null, pos, SoundEvents.BLOCK_TRIPWIRE_CLICK_OFF, SoundCategory.BLOCKS, .6f, .85f);
            operator = null;
        }
    }

    @Override public boolean onSyncedBlockEvent(int type, int data) {
        if (type != PULL || world == null) return false;
        if (world.isClient()) {
            started = world.getTime();
            span = data;
        }
        return true;
    }

    public float bladeOffset(float delta) {
        if (world == null) return 0;
        return span - (world.getTime() - started + delta) / TICKS_PER_BLOCK;
    }
}
