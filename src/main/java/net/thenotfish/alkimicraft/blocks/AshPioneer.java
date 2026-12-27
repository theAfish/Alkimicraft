package net.thenotfish.alkimicraft.blocks;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.Block;
import net.minecraft.block.PlantBlock;
import net.minecraft.block.ShapeContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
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
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.world.LoadedChunks;

import static net.minecraft.state.property.Properties.AGE_3;

/** Local growth schedules are independent of the world's random tick speed. */
public class AshPioneer extends PlantBlock {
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

    protected net.minecraft.state.property.IntProperty healthProperty() { return PlantVitality.STRESS; }

    @Override protected void appendProperties(StateManager.Builder<Block, BlockState> builder) {
        builder.add(AGE_3, healthProperty());
    }

    @Override public VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext ctx) {
        int age = state.get(AGE_3);
        return BrushBarrier.outline(state, switch (kind) {
            case CINDERMOSS -> MatConnections.outline(world, pos, state);
            case EMBERBUD -> PlantOutlines.EMBERBUD[age];
            case OCHRE_ROSETTE -> PlantOutlines.ROSETTE[age];
            case FROSTBELL -> PlantOutlines.FROSTBELL[age];
            case PLUMEGRASS -> PlantOutlines.PLUMEGRASS[age];
        });
    }

    @Override public BlockState getPlacementState(ItemPlacementContext ctx) {
        var pos = ctx.getBlockPos();
        var world = ctx.getWorld();
        if (!world.getFluidState(pos).isEmpty()) return null;
        var soil = world.getBlockState(pos.down());
        // A colony can remain on the sand it just made, but cannot be sown there.
        if (kind == Kind.CINDERMOSS && !soil.isOf(BlockInit.ASH_BLOCK)) return null;
        if (kind == Kind.OCHRE_ROSETTE && !soil.isOf(Blocks.GRAVEL)) return null;
        if (kind == Kind.FROSTBELL && water(world, pos) != Need.GROW) return null;
        return BrushBarrier.plant(getDefaultState(), world.getBlockState(pos));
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
        return switch (PlantWater.nearRoots(world, pos)) {
            case POLLUTED -> Need.POLLUTED;
            case FRESH -> Need.GROW;
            case DRY, EDGE -> Need.WATER;
        };
    }

    private Need condition(ServerWorld world, BlockPos pos, int age, float wind) {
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

    // Wind dries the growing tips. Slight variation keeps adjacent plants out of sync.
    private static int localDelay(ServerWorld world, BlockPos pos, float seconds) {
        float drying = 1f + .5f * AshWind.strength(world, pos);
        return Math.round(seconds * drying * (.92f + .16f * world.random.nextFloat()));
    }

    protected int delay(ServerWorld world, BlockPos pos) {
        return switch (kind) {
            case EMBERBUD -> localDelay(world, pos, 45);
            case CINDERMOSS -> {
                // Expose the first grains early. Re-evaluate nearby buds between layers
                // so a bud planted alongside the spores can speed up the deeper work.
                var soil = world.getBlockState(pos.down());
                int layer = soil.isOf(BlockInit.ASH_BLOCK) ? soil.get(AshBlock.CLEANED) : 0;
                int seconds = switch (layer) {
                    case 0 -> 135;
                    case 1 -> 210;
                    case 2 -> 240;
                    default -> 255;
                };
                float pace = switch (AshWind.emberScore(world, pos) / 10) {
                    case 3 -> .25f;
                    case 2 -> .50f;
                    case 1 -> .75f;
                    default -> 1f;
                };
                yield localDelay(world, pos, seconds * pace / 4);
            }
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
        float wind = AshWind.strength(world, pos);
        if (!PlantVitality.canGrow(world, pos, state, wind)) {
            world.scheduleBlockTick(pos, this, 100);
            return;
        }
        growIfReady(state, world, pos, random, wind);
    }

    // The caller has checked placement and health for this stage. Wind
    // pioneers also complete their intermediate phases before arriving here.
    final void growIfReady(BlockState state, ServerWorld world, BlockPos pos, Random random, float wind) {
        int age = state.get(AGE_3);
        var need = condition(world, pos, age, wind);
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
            if (!LoadedChunks.contains(world, p)) continue;
            if (world.getBlockState(p).isOf(BlockInit.ASH_BLOCK)) p = p.up();
            else if (world.isAir(p.down())) p = p.down();
            if ((!world.isAir(p) && world.getBlockState(p) != BlockInit.BRUSH_BARRIER.getDefaultState())
                    || !world.getBlockState(p.down()).isOf(BlockInit.ASH_BLOCK)) continue;
            int score = AshWind.emberScore(world, p);
            if (score <= 0 || score < best) continue;
            if (score > best) {
                best = score;
                ties = 0;
            }
            if (random.nextInt(++ties) == 0) target = p;
        }
        if (target != null) world.setBlockState(target, BrushBarrier.plant(getDefaultState(), world.getBlockState(target)));
    }

    protected void inspect(ServerWorld world, BlockPos pos, BlockState state, PlayerEntity player) {
        int age = state.get(AGE_3);
        var need = age == 3 ? Need.READY : condition(world, pos, age, AshWind.strength(world, pos));
        String key = "ashplant." + need.name().toLowerCase(Locale.ROOT);
        if (need == Need.READY) key += "." + kind.name().toLowerCase(Locale.ROOT);
        if (kind == Kind.CINDERMOSS && need == Need.GROW) {
            var soil = world.getBlockState(pos.down());
            if (soil.isOf(BlockInit.ASH_BLOCK)) key = "ashplant.sand." + soil.get(AshBlock.CLEANED);
        }
        player.sendMessage(Text.translatable("pioneer.status", getName(), Text.translatable(key)), true);
    }

    @Override protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (BrushBarrier.dismantle(state, world, pos, player, hit)) return ActionResult.success(world.isClient());
        if (!player.getMainHandStack().isEmpty()) return ActionResult.PASS;
        if (player.isSneaking() && player.getOffHandStack().isEmpty()) {
            if (world instanceof ServerWorld server) inspect(server, pos, state, player);
            return ActionResult.success(world.isClient());
        }
        if (state.get(AGE_3) != 3 || kind == Kind.EMBERBUD || kind == Kind.PLUMEGRASS || player.isSneaking()
                || !player.canModifyBlocks() || !world.canPlayerModifyAt(player, pos)) return ActionResult.PASS;
        if (world instanceof ServerWorld server) {
            if (kind == Kind.FROSTBELL) {
                var crop = new ItemStack(ItemInit.DEWDROP);
                world.setBlockState(pos, state.with(AGE_3, 1));
                world.scheduleBlockTick(pos, this, delay(server, pos) * 20);
                player.getInventory().offerOrDrop(crop);
            } else if (BrushBarrier.planted(state)) {
                if (world.setBlockState(pos, BlockInit.BRUSH_BARRIER.getDefaultState()))
                    Block.dropStacks(state.with(BrushBarrier.GRID, false), server, pos, null, player, ItemStack.EMPTY);
            } else {
                world.breakBlock(pos, true, player);
            }
        }
        return ActionResult.success(world.isClient());
    }
}
