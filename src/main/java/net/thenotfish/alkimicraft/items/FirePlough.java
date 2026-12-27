package net.thenotfish.alkimicraft.items;

import net.minecraft.block.*;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.weather.AshStorm;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.blocks.Kindling;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.World;
import net.minecraft.world.event.GameEvent;

public class FirePlough extends Item {
    public FirePlough(Item.Settings settings) {
        super(settings);
    }

    public ActionResult useOnBlock(ItemUsageContext context) {
        World world = context.getWorld();
        BlockPos blockPos = context.getBlockPos();
        BlockState blockState = world.getBlockState(blockPos);
        if (blockState.isOf(BlockInit.KINDLING) || blockState.isOf(BlockInit.TIPI_FIRE)) {
            var weather = world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                    && world.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE)
                    ? AshWind.forecast(world.getTime()) : new AshWind.Weather(0, 0, 0);
            return ignite(context, weather);
        }
        // Aiming at the ground between the sticks must not create ordinary fire.
        if (world.getBlockState(blockPos.offset(context.getSide())).isOf(BlockInit.KINDLING)) return ActionResult.FAIL;
        boolean bl = false;
        if (!CampfireBlock.canBeLit(blockState) && !CandleBlock.canBeLit(blockState) && !CandleCakeBlock.canBeLit(blockState)) {
            blockPos = blockPos.offset(context.getSide());
            if (AbstractFireBlock.canPlaceAt(world, blockPos, context.getHorizontalPlayerFacing())) {
                playUseSound(world, blockPos);
                world.setBlockState(blockPos, AbstractFireBlock.getState(world, blockPos));
                world.emitGameEvent(context.getPlayer(), GameEvent.BLOCK_PLACE, blockPos);
                bl = true;
            }
        } else {
            playUseSound(world, blockPos);
            world.setBlockState(blockPos, blockState.with(Properties.LIT, true));
            world.emitGameEvent(context.getPlayer(), GameEvent.BLOCK_PLACE, blockPos);
            bl = true;
        }

        if (bl) {
            context.getStack().decrement(1);
            return ActionResult.success(world.isClient);
        } else {
            return ActionResult.FAIL;
        }
    }

    private static void playUseSound(World world, BlockPos pos) {
        Random random = world.getRandom();
        world.playSound(null, pos, SoundEvents.BLOCK_CAMPFIRE_CRACKLE, SoundCategory.BLOCKS, 1.0F, (random.nextFloat() - random.nextFloat()) * 0.2F + 1.0F);
    }

    public static ActionResult ignite(ItemUsageContext context, AshWind.Weather weather) {
        World world = context.getWorld();
        BlockPos blockPos = context.getBlockPos();
        BlockState blockState = world.getBlockState(blockPos);
        if (!blockState.isOf(BlockInit.KINDLING) && !blockState.isOf(BlockInit.TIPI_FIRE)) return ActionResult.PASS;
        var player = context.getPlayer();
        if (!context.getStack().isOf(ItemInit.FIRE_PLOUGH) || context.getStack().isEmpty()
                || player == null || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, blockPos)
                || !Kindling.safe(world, blockPos)) return ActionResult.FAIL;
        boolean pile = blockState.isOf(BlockInit.KINDLING);
        if (pile ? blockState.get(Kindling.STICKS) != 4 : blockState.get(Properties.LIT))
            return ActionResult.FAIL;
        // Wind at the tinder, not at the player's head. Failed attempts
        // leave both the pile and the fire plough intact.
        if (world instanceof ServerWorld server && weather.storm() >= .4f
                && weather.openWind(blockPos.getY()) * AshStorm.exposure(world,
                Vec3d.ofBottomCenter(blockPos), .18f, weather) > .72f) {
            server.spawnParticles(ParticleTypes.SMOKE, blockPos.getX() + .5, blockPos.getY() + .15,
                    blockPos.getZ() + .5, 0, weather.x(), .12, weather.z(), .15);
            server.playSound(null, blockPos, SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.BLOCKS, .25f, 1.4f);
            return ActionResult.CONSUME;
        }
        var fire = pile ? BlockInit.TIPI_FIRE.getDefaultState()
                .with(Properties.HORIZONTAL_FACING, context.getHorizontalPlayerFacing().getOpposite()) : blockState;
        if (!world.isClient) {
            if (!world.setBlockState(blockPos, fire.with(Properties.LIT, true))) return ActionResult.FAIL;
            if (!player.isCreative()) context.getStack().decrement(1);
            playUseSound(world, blockPos);
            world.emitGameEvent(player, GameEvent.BLOCK_PLACE, blockPos);
        }
        return ActionResult.success(world.isClient);
    }
}
