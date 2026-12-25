package net.thenotfish.alkimicraft.blocks;

import java.util.Map;
import net.minecraft.text.Text;
import net.minecraft.world.GameRules;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.minecraft.block.*;
import net.minecraft.block.cauldron.CauldronBehavior;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityTicker;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.pathing.NavigationType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluid;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.NamedScreenHandlerFactory;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.stat.Stats;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.ItemActionResult;
import net.minecraft.util.ItemScatterer;
import net.minecraft.util.function.BooleanBiFunction;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.blocks.entities.WoodenBarrelEntity;
import net.thenotfish.alkimicraft.init.BlockEntityInit;
import net.thenotfish.alkimicraft.init.tags.BlockTagsInit;
import org.jetbrains.annotations.Nullable;

public abstract class AbstractWoodenBarrel extends BlockWithEntity implements BlockEntityProvider {
    protected static final VoxelShape OUTLINE_SHAPE;
    private static final VoxelShape RAYCAST_SHAPE = createCuboidShape(2.0D, 4.0D, 2.0D, 14.0D, 16.0D, 14.0D);
    private final Map<Item, CauldronBehavior> behaviorMap;

    public ItemActionResult onUseWithItem(net.minecraft.item.ItemStack heldStack, BlockState state, World world, BlockPos pos, PlayerEntity player, Hand hand, BlockHitResult hit) {
        ItemStack itemStack = player.getStackInHand(hand);
        boolean collector = state.isOf(BlockInit.WOODEN_BARREL_SEWAGE)
                || (state.isOf(BlockInit.WOODEN_BARREL) && world.getRegistryKey() == AlkimiCraft.WORLD_KEY);
        if (collector && itemStack.isOf(ItemInit.SOOT_DEW)) {
            if (world instanceof ServerWorld server && player.canModifyBlocks() && server.canPlayerModifyAt(player, pos)) {
                int level = getLevel(state);
                int add = Math.min(3 - level, itemStack.getCount() / 2);
                if (level == 3) {
                    player.sendMessage(Text.translatable("rainbarrel.full", level), true);
                } else if (!(world.getBlockEntity(pos) instanceof WoodenBarrelEntity barrel) || !barrel.isEmpty()) {
                    player.sendMessage(Text.translatable("soot.empty"), true);
                } else if (add == 0) {
                    player.sendMessage(Text.translatable("soot.pair"), true);
                } else if (world.setBlockState(pos, BlockInit.WOODEN_BARREL_SEWAGE.getDefaultState()
                        .with(Properties.LEVEL_3, level + add))) {
                    itemStack.decrementUnlessCreative(2 * add, player);
                    player.sendMessage(Text.translatable(level + add == 3 ? "rainbarrel.full" : "soot.added", level + add), true);
                }
            }
            return ItemActionResult.success(world.isClient);
        }
        boolean bucket = itemStack.isOf(ItemInit.WOODEN_BUCKET) || itemStack.isOf(net.minecraft.item.Items.BUCKET);
        if (collector && (itemStack.isEmpty() || (bucket && !isFull(state)))
                && world.getBlockEntity(pos) instanceof WoodenBarrelEntity barrel && barrel.isEmpty()) {
            if (world instanceof ServerWorld server) {
                var climate = DryClimate.get(server);
                int level = getLevel(state);
                String hint = level == 3 ? "full" : !DryClimate.exposed(server, pos) ? "roof"
                        : !server.getGameRules().getBoolean(GameRules.DO_WEATHER_CYCLE) ? "paused"
                        : climate.sample(pos).rain() > .01f ? "wet" : "dry";
                player.sendMessage(Text.translatable("rainbarrel." + hint, level, Math.round(100 * climate.report(server, pos).humidity()),
                        barrel.progressPercent()), true);
            }
            return ItemActionResult.success(world.isClient);
        }
        if (!itemStack.isEmpty()){
            CauldronBehavior cauldronBehavior = this.behaviorMap.get(itemStack.getItem());
            if (cauldronBehavior == null) return ItemActionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            return cauldronBehavior.interact(state, world, pos, player, hand, itemStack);
        } else if (!world.isClient) {

            NamedScreenHandlerFactory screenHandlerFactory = state.createScreenHandlerFactory(world, pos);

            if (screenHandlerFactory != null) {

                player.openHandledScreen(screenHandlerFactory);
                player.incrementStat(Stats.INTERACT_WITH_CRAFTING_TABLE);
                return ItemActionResult.CONSUME;
            }
            return ItemActionResult.FAIL;
        }
        return ItemActionResult.SUCCESS;
    }

    @Nullable
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(World world, BlockState state, BlockEntityType<T> type) {
        return world.isClient ? null : validateTicker(type, BlockEntityInit.WOODEN_BARREL_ENTITY, WoodenBarrelEntity::tick);
    }

    @Override
    public void onStateReplaced(BlockState state, World world, BlockPos pos, BlockState newState, boolean moved) {
        if (state.getBlock() != newState.getBlock() && !newState.isIn(BlockTagsInit.WOODEN_BARREL)) {
            BlockEntity blockEntity = world.getBlockEntity(pos);
            if (blockEntity instanceof WoodenBarrelEntity) {
                ItemScatterer.spawn(world, pos, (WoodenBarrelEntity)blockEntity);

                world.updateComparators(pos,this);
            }
            super.onStateReplaced(state, world, pos, newState, moved);
        }
    }

    protected double getFluidHeight(BlockState state) {
        return 0.0D;
    }

    protected boolean isEntityTouchingFluid(BlockState state, BlockPos pos, Entity entity) {
        return entity.getY() < (double)pos.getY() + this.getFluidHeight(state) && entity.getBoundingBox().maxY > (double)pos.getY() + 0.25D;
    }

    public AbstractWoodenBarrel(Settings settings, Map<Item, CauldronBehavior> behaviorMap) {
        super(settings);
        this.behaviorMap = behaviorMap;
    }

    public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return OUTLINE_SHAPE;
    }

    public boolean hasComparatorOutput(BlockState state) {
        return true;
    }

    public boolean canPathfindThrough(BlockState state, BlockView world, BlockPos pos, NavigationType type) {
        return false;
    }

    public abstract boolean isFull(BlockState state);

    public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        BlockPos blockPos = PointedDripstoneBlock.getDripPos(world, pos);
        if (blockPos != null) {
            Fluid fluid = PointedDripstoneBlock.getDripFluid(world, blockPos);
            if (fluid != Fluids.EMPTY && this.canBeFilledByDripstone(fluid)) {
                this.fillFromDripstone(state, world, pos, fluid);
            }
        }
    }

    protected boolean canBeFilledByDripstone(Fluid fluid) {
        return false;
    }

    protected void fillFromDripstone(BlockState state, World world, BlockPos pos, Fluid fluid) {
    }
    static {
        OUTLINE_SHAPE = VoxelShapes.combineAndSimplify(VoxelShapes.fullCube(), RAYCAST_SHAPE, BooleanBiFunction.ONLY_FIRST);
    }

    public static int getLevel(BlockState state){
        if (state.contains(Properties.LEVEL_3)){
            return state.get(Properties.LEVEL_3);
        }
        return 0;
    }

    @Nullable
    @Override
    public BlockEntity createBlockEntity(BlockPos pos, BlockState state) {
        return new WoodenBarrelEntity(pos, state);
    }

    @Override
    public BlockRenderType getRenderType(BlockState state) {
        return BlockRenderType.MODEL;
    }

    @Override
    public int getComparatorOutput(BlockState state, World world, BlockPos pos) {
        return ScreenHandler.calculateComparatorOutput(world.getBlockEntity(pos));
    }
}
