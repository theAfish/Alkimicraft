package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.fluid.Fluids;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.BlockSoundGroup;
import net.minecraft.state.StateManager;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.world.BlockView;
import net.minecraft.world.Heightmap;
import net.minecraft.world.World;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.FluidInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;

import static net.minecraft.state.property.Properties.AGE_3;

/** The first succession uses short, scheduled growth cycles so even one small
 * patch can reliably establish a colony without changing global random tick speed. */
public final class AshPioneer extends PlantBlock {
    public enum Kind { EMBERBUD, CINDERMOSS, PLUMEGRASS, OCHRE_ROSETTE, FROSTBELL }
    private enum Need { GROW, WEATHER, GUST, SHELTER, WIND, SKY, WATER, POLLUTED, LIGHT, NIGHT, READY }
    private final Kind kind;

    public AshPioneer(Kind kind) {
        this(kind, Settings.create().noCollision().nonOpaque().breakInstantly().sounds(BlockSoundGroup.GRASS)
                .luminance(s -> kind == Kind.EMBERBUD ? s.get(AGE_3) * 3 : 0));
    }

    private AshPioneer(Kind kind, Settings settings) {
        super(settings);
        this.kind = kind;
        setDefaultState(getDefaultState().with(AGE_3, 0));
    }

    @Override protected MapCodec<AshPioneer> getCodec() {
        return createCodec(settings -> new AshPioneer(kind, settings));
    }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE_3);
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        int age = state.get(AGE_3);
        return switch (kind) {
            case CINDERMOSS -> MatConnections.outline(world, pos, state);
            case EMBERBUD -> PlantOutlines.EMBERBUD[age];
            case OCHRE_ROSETTE -> PlantOutlines.ROSETTE[age];
            case FROSTBELL -> PlantOutlines.FROSTBELL[age];
            case PLUMEGRASS -> PlantOutlines.PLUMEGRASS[age];
        };
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        var pos = ctx.getBlockPos();
        var world = ctx.getWorld();
        if (!world.getFluidState(pos).isEmpty()) return null;
        var soil = world.getBlockState(pos.down());
        // A colony can remain on the sand it just made, but cannot be sown there.
        if (kind == Kind.CINDERMOSS && !soil.isOf(BlockInit.ASH_BLOCK)) return null;
        if (kind == Kind.OCHRE_ROSETTE && !soil.isOf(Blocks.GRAVEL)) return null;
        if (kind == Kind.FROSTBELL) {
            Need supply = water(world, pos);
            if (supply != Need.GROW) {
                if (!world.isClient() && ctx.getPlayer() != null)
                    ctx.getPlayer().sendMessage(Text.translatable("ashplant." + supply.name().toLowerCase(Locale.ROOT)), true);
                return null;
            }
        }
        return getDefaultState();
    }

    @Override protected boolean canPlantOnTop(BlockState soil, BlockView world, BlockPos pos) {
        return switch (kind) {
            case EMBERBUD -> soil.isOf(BlockInit.ASH_BLOCK);
            case CINDERMOSS -> soil.isOf(BlockInit.ASH_BLOCK) || soil.isOf(Blocks.SAND);
            case PLUMEGRASS -> soil.isOf(Blocks.SAND) || soil.isOf(BlockInit.LOAMY_SAND);
            case OCHRE_ROSETTE -> soil.isOf(Blocks.GRAVEL) || soil.isOf(Blocks.SAND);
            case FROSTBELL -> soil.isOf(Blocks.SAND) || soil.isOf(BlockInit.LOAMY_SAND) || soil.isOf(BlockInit.SANDY_LOAM);
        };
    }

    private static Need water(World world, BlockPos pos) {
        boolean fresh = false;
        for (var p : BlockPos.iterate(pos.add(-2, -2, -2), pos.add(2, 1, 2))) {
            if (!world.isChunkLoaded(p)) continue;
            var fluid = world.getFluidState(p).getFluid();
            if (fluid == FluidInit.TOXIC_SEWAGE_STILL || fluid == FluidInit.TOXIC_SEWAGE_FLOW) return Need.POLLUTED;
            fresh |= Fluids.WATER.matchesType(fluid);
        }
        return fresh ? Need.GROW : Need.WATER;
    }

    private Need condition(ServerWorld world, BlockPos pos, int age) {
        if (age == 3) return Need.READY;
        float wind = AshWind.strength(world, pos);
        return switch (kind) {
            case EMBERBUD -> wind >= (age == 0 ? .30f : .50f) ? Need.SHELTER : Need.GROW;
            case CINDERMOSS -> wind > .70f ? Need.GUST : Need.GROW;
            case PLUMEGRASS -> {
                if (world.getBaseLightLevel(pos, 0) < 9) yield Need.LIGHT;
                if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY && wind < .1f) yield Need.WIND;
                yield wind > .8f ? Need.GUST : Need.GROW;
            }
            case OCHRE_ROSETTE -> {
                if (world.getBaseLightLevel(pos, 0) < 9) yield Need.LIGHT;
                var nearby = water(world, pos);
                yield nearby == Need.WATER && world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                        && world.isSkyVisible(pos) ? Need.WEATHER : nearby;
            }
            case FROSTBELL -> {
                var nearby = water(world, pos);
                if (nearby != Need.GROW) yield nearby;
                if (world.getTopY(Heightmap.Type.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY()) yield Need.SKY;
                if (wind > .35f) yield Need.SHELTER;
                yield age == 2 && !world.isNight() ? Need.NIGHT : Need.GROW;
            }
        };
    }

    private int delay(ServerWorld world, BlockPos pos) {
        return switch (kind) {
            case EMBERBUD -> 16;
            case CINDERMOSS -> switch (AshWind.emberScore(world, pos) / 10) {
                case 3 -> 12;
                case 2 -> 16;
                case 1 -> 20;
                default -> 24;
            };
            case PLUMEGRASS -> 22;
            case OCHRE_ROSETTE -> world.getRegistryKey() == AlkimiCraft.WORLD_KEY
                    && water(world, pos) != Need.GROW ? DryClimate.weatheringSeconds(world, pos) : 28;
            case FROSTBELL -> {
                // Even next to purified water, cool, humid air fills a bell faster.
                if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY) yield 90;
                var air = DryClimate.get(world).report(world, pos);
                float cooling = Math.clamp((45f - air.temperature()) / 30f, 0f, 1f);
                yield Math.round(150 - 120 * cooling * air.humidity());
            }
        };
    }

    @Override protected void onBlockAdded(BlockState state, World world, BlockPos pos, BlockState old, boolean notify) {
        super.onBlockAdded(state, world, pos, old, notify);
        if (world instanceof ServerWorld server && !old.isOf(this) && state.get(AGE_3) < 3)
            world.scheduleBlockTick(pos, this, 20 * delay(server, pos));
    }

    @Override public void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        int age = state.get(AGE_3);
        if (age >= 3 || !state.canPlaceAt(world, pos)) return;
        var need = condition(world, pos, age);
        if (need != Need.GROW && need != Need.WEATHER) {
            world.scheduleBlockTick(pos, this, 100);
            return;
        }
        int next = age + 1;
        var ground = pos.down();
        var soil = world.getBlockState(ground);
        if (kind == Kind.CINDERMOSS) {
            if (!soil.isOf(BlockInit.ASH_BLOCK)) return;
            var cleaned = AshBlock.clean(soil);
            world.setBlockState(ground, cleaned);
            if (cleaned.isOf(Blocks.SAND)) {
                next = 3;
                spread(world, pos, random);
            } else {
                next = Math.min(2, cleaned.get(AshBlock.CLEANED));
            }
        } else if (kind == Kind.OCHRE_ROSETTE && next == 3 && soil.isOf(Blocks.GRAVEL)) {
            world.setBlockState(ground, Blocks.SAND.getDefaultState());
        }
        if (!world.getBlockState(pos).isOf(this)) return;
        world.setBlockState(pos, state.with(AGE_3, next));
        if (next < 3) world.scheduleBlockTick(pos, this, delay(world, pos) * 20);
    }

    // One daughter per conversion, bounded by living buds and unprocessed ash.
    private void spread(ServerWorld world, BlockPos pos, Random random) {
        int best = 0, ties = 0;
        BlockPos target = null;
        for (var dir : Direction.Type.HORIZONTAL) {
            var p = pos.offset(dir);
            if (!world.isChunkLoaded(p)) continue;
            if (world.getBlockState(p).isOf(BlockInit.ASH_BLOCK)) p = p.up();
            else if (world.isAir(p.down())) p = p.down();
            if (!world.isAir(p) || !world.getBlockState(p.down()).isOf(BlockInit.ASH_BLOCK)) continue;
            int score = AshWind.emberScore(world, p);
            if (score <= 0 || score < best) continue;
            if (score > best) {
                best = score;
                ties = 0;
            }
            if (random.nextInt(++ties) == 0) target = p;
        }
        if (target != null) world.setBlockState(target, getDefaultState());
    }

    @Override public void onPlaced(World world, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (world instanceof ServerWorld server && placer instanceof PlayerEntity player)
            inspect(server, pos, state, player);
    }

    private void inspect(ServerWorld world, BlockPos pos, BlockState state, PlayerEntity player) {
        int age = state.get(AGE_3);
        var need = condition(world, pos, age);
        String key = "ashplant." + need.name().toLowerCase(Locale.ROOT);
        if (need == Need.READY) key += "." + kind.name().toLowerCase(Locale.ROOT);
        var message = Text.translatable("pioneer.stage", age, Text.translatable(key));
        var soil = world.getBlockState(pos.down());
        if (kind == Kind.CINDERMOSS && soil.isOf(BlockInit.ASH_BLOCK) && need == Need.GROW)
            message.append(Text.translatable("ashplant.sand", soil.get(AshBlock.CLEANED) * 25, delay(world, pos)));
        if (world.getRegistryKey() == AlkimiCraft.WORLD_KEY)
            message.append(Text.translatable("ashplant.windValue", Math.round(100 * AshWind.strength(world, pos))));
        player.sendMessage(message, true);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        if (world instanceof ServerWorld server) {
            if (state.get(AGE_3) != 3 || kind == Kind.EMBERBUD || player.isSneaking()
                    || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) {
                inspect(server, pos, state, player);
            } else if (kind == Kind.FROSTBELL || kind == Kind.PLUMEGRASS) {
                var crop = kind == Kind.FROSTBELL ? new ItemStack(ItemInit.DEWDROP) : new ItemStack(Items.STICK, 2);
                world.setBlockState(pos, state.with(AGE_3, 1));
                world.scheduleBlockTick(pos, this, delay(server, pos) * 20);
                player.getInventory().offerOrDrop(crop);
            } else {
                world.breakBlock(pos, true, player);
            }
        }
        return ActionResult.success(world.isClient());
    }
}
