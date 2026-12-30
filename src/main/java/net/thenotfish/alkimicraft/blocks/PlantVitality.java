package net.thenotfish.alkimicraft.blocks;

import java.util.Map;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.fluid.Fluids;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.state.property.IntProperty;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.random.Random;
import net.thenotfish.alkimicraft.AlkimiCraft;
import net.thenotfish.alkimicraft.init.BlockInit;
import net.thenotfish.alkimicraft.init.ItemInit;
import net.thenotfish.alkimicraft.water.SoilMoisture;
import net.thenotfish.alkimicraft.weather.AshWind;
import net.thenotfish.alkimicraft.weather.DryClimate;
import net.thenotfish.alkimicraft.weather.SurfaceClimate;

import static java.util.Map.entry;

/** Environmental health is independent of growth ticks and harvest maturity.
 * Stress stays with transplanted saplings. It never passes to the next crop on a plot. */
public final class PlantVitality {
    public static final IntProperty STRESS = IntProperty.of("stress", 0, 8);
    public enum Response { GROW, REST, HARM }
    private PlantVitality() {}

    // Effective root water, daily-mean heat, wind and root flooding tolerance.
    // The gap between survival and growth allows dormancy without permanent injury.
    private record Niche(float survive, float grow, float cold, float hot, float wind, float flooding) {}

    // Lazy so block-state constructors can safely refer to STRESS while registering blocks.
    private static final class Species {
        static final Map<Block, Niche> ALL = Map.ofEntries(
                entry(BlockInit.ASH_FUNGUS,           new Niche(0, .11f, 0, 46, .77f, 0.48f)),
                entry(BlockInit.CINDER_SPROUT,        new Niche(0, .095f, 2, 49, .86f, 0.29f)),
                entry(BlockInit.EMBERBUD,             new Niche(0, 0, 2, 53, .50f, 0.25f)),
                entry(BlockInit.CINDERMOSS,           new Niche(0, 0, 0, 51, .70f, 0.24f)),
                entry(BlockInit.ROCK_LICHEN,          new Niche(0, 0, -5, 50, .97f, 0.48f)),
                entry(BlockInit.OCHRE_ROSETTE,        new Niche(0, 0, 3, 49, .90f, 0.27f)),
                entry(BlockInit.PLUMEGRASS,           new Niche(.105f, .13f, 8, 46, .80f, 0.55f)),
                entry(BlockInit.ARTEMISIA_ARENARIA,   new Niche(.09f, .12f, 4, 47, .83f, 0.43f)),
                entry(BlockInit.SEA_BUCKTHORN,        new Niche(.16f, .22f, 0, 43, .78f, 0.47f)),
                entry(BlockInit.DESERT_POPLAR_SAPLING,new Niche(.23f, .31f, 4, 42, .71f, 0.62f)),
                entry(BlockInit.POPLAR_ROOT,          new Niche(.14f, .22f, 0, 47, 1, 0.78f)),
                entry(BlockInit.FROSTBELL,            new Niche(.35f, .46f, -2, 40, .55f, 0.95f)),
                entry(BlockInit.SAND_CRUST,           new Niche(.17f, .27f, 1, 46, .91f, 0.87f)),
                entry(BlockInit.GLASSWORT,            new Niche(.19f, .29f, 3, 45, .72f, 0.97f)),
                entry(BlockInit.RESURRECTION_GRASS,   new Niche(.12f, .30f, 2, 45, .73f, 0.38f)),
                entry(BlockInit.FERTILE_BEANS,        new Niche(.32f, .41f, 10, 39, .56f, 0.6f)),
                entry(BlockInit.IRON_ROOT_GRASS,      new Niche(.11f, .17f, 3, 46, .81f, 0.46f)),
                entry(BlockInit.COPPER_ELSHOLTZIA,    new Niche(.22f, .32f, 5, 42, .68f, 0.59f)),
                entry(BlockInit.STAR_LAUREL_SEEDLING, new Niche(.36f, .45f, 8, 37, .55f, 0.62f)),
                entry(BlockInit.STAR_LAUREL_SAPLING,  new Niche(.32f, .42f, 6, 39, .62f, 0.68f)),
                entry(BlockInit.SNOW_LANTERN_PLANT,   new Niche(.31f, .38f, -4, 35, .61f, 0.83f)),
                entry(BlockInit.PENCIL_PLANT_TOP,     new Niche(.09f, .14f, 5, 48, .85f, 0.31f)),
                entry(BlockInit.JUJUBE_TOP,           new Niche(.18f, .25f, 3, 44, .76f, 0.48f)),
                entry(BlockInit.SPARSE_GRASS_BLOCK,   new Niche(.20f, .29f, 0, 43, .87f, 0.64f))
        );
    }

    public static boolean tracked(BlockState state) {
        return Species.ALL.containsKey(state.getBlock());
    }

    public static Block[] blocks() {
        return Species.ALL.keySet().toArray(Block[]::new);
    }

    // Keep the names and ranges of both pre-existing save properties.
    private static IntProperty property(BlockState state) {
        if (state.isOf(BlockInit.PLUMEGRASS)) return PlumeDew.DROUGHT;
        if (state.getBlock() instanceof WindPioneer) return WindPioneer.STRESS;
        return STRESS;
    }

    public static int stress(BlockState state) {
        return state.get(property(state));
    }

    public static int tint(BlockState state) {
        int damage = stress(state);
        if (damage >= 5) return 0x985938;
        if (damage >= 2) return 0xE9A956;
        if (!state.isOf(BlockInit.PLUMEGRASS)) return 0xFFFFFF;
        int wet = state.get(PlumeDew.BEADS);
        return (255 - 17 * wet) << 16 | (255 - 9 * wet) << 8 | 255 - 4 * wet;
    }

    public static boolean established(BlockState state) {
        if (state.contains(Properties.AGE_3)) return state.get(Properties.AGE_3) == 3;
        if (state.contains(Properties.AGE_5)) return state.get(Properties.AGE_5) >= 3;
        if (state.contains(Properties.AGE_7)) return state.get(Properties.AGE_7) >= 6;
        return !state.isOf(BlockInit.STAR_LAUREL_SAPLING);
    }

    // Normalize the diurnal part of RH back to mean temperature. Restored
    // sand holds some water even without irrigation. Dense foliage slows loss.
    private static float rootWater(BlockState state, DryClimate.Report air, float dailyHeat) {
        float vapor = air.humidity() * (float) Math.exp(dailyHeat / 29);
        if (state.isOf(BlockInit.PLUMEGRASS) || state.isOf(BlockInit.ARTEMISIA_ARENARIA))
            return .60f * air.ground() + .40f * vapor;
        return .26f * air.ground() + .215f * air.cover() + Math.min(.29f, vapor) + .12f * air.storage();
    }

    // Oxygen supply at the roots, not humidity at the leaves. A bank with
    // one wet face can irrigate a plant without submerging the whole bed.
    private static float saturation(ServerWorld world, BlockPos root, DryClimate.Report air) {
        var soil = world.getBlockState(root);
        boolean drained = soil.isOf(Blocks.SAND) || soil.isOf(BlockInit.ASH_BLOCK) || soil.isOf(Blocks.GRAVEL);
        float load = air.storage() * (drained ? .27f : .36f);
        var p = new BlockPos.Mutable();
        for (var face : net.minecraft.util.math.Direction.values()) {
            if (face == net.minecraft.util.math.Direction.UP) continue;
            p.set(root, face);
            var fluid = world.getFluidState(p);
            if (Fluids.WATER.matchesType(fluid.getFluid()) || PlantWater.polluted(fluid.getFluid()))
                load += (face == net.minecraft.util.math.Direction.DOWN ? .30f : .20f) * fluid.getHeight();
        }
        return Math.min(1, load);
    }

    private static boolean irrigated(ServerWorld world, BlockPos pos, BlockPos root, boolean saltTolerant) {
        for (var p : BlockPos.iterate(pos.add(-2, -2, -2), pos.add(2, 1, 2))) {
            var state = world.getBlockState(p);
            if (PlantWater.fresh(state, p.getY() - root.getY())
                    || saltTolerant && PlantWater.polluted(state.getFluidState().getFluid()))
                return true;
        }
        return false;
    }

    public static Response response(ServerWorld world, BlockPos pos, BlockState state,
                                    DryClimate.Report air, long day, float wind) {
        var niche = Species.ALL.get(state.getBlock());
        boolean adult = established(state);
        float dailyHeat = SurfaceClimate.dailyHeat(day);
        float temperature = air.temperature() - dailyHeat;
        float limit = niche.wind + (adult ? .1f : 0);
        if (state.isOf(BlockInit.EMBERBUD)) {
            // The wind sampler already includes the bud's own shelter.
            limit = switch (state.get(Properties.AGE_3)) {
                case 0 -> .50f;
                case 3 -> .47f;
                default -> .65f;
            };
        }
        if (wind > limit || temperature < niche.cold - (adult ? 2 : 0)
                || temperature > niche.hot + (adult ? 2 : 0)) return Response.HARM;

        if (!world.isRegionLoaded(pos.getX() - 2, pos.getY() - 2, pos.getZ() - 2,
                pos.getX() + 2, pos.getY() + 1, pos.getZ() + 2)) return Response.REST;
        var root = PlantWater.root(state, pos);
        int moisture = SoilMoisture.at(world, root);
        boolean saltTolerant = state.isOf(BlockInit.GLASSWORT);
        if (moisture < 0 && !saltTolerant) return Response.HARM;
        float flooding = saturation(world, root, air);
        float tolerance = niche.flooding * (adult ? 1 : .90f);
        if (flooding > tolerance) return Response.HARM;
        // A full root bed adds half the available water scale, regardless of its pore capacity.
        float reserve = rootWater(state, air, dailyHeat);
        if (moisture != 0) reserve += .5f * Math.abs(moisture) / SoilMoisture.capacity(world.getBlockState(root));
        if (reserve < niche.grow && irrigated(world, pos, root, saltTolerant)) reserve = 1;
        if (reserve < niche.survive * (adult ? .88f : 1f)) return Response.HARM;
        if (flooding > tolerance * .82f || reserve < niche.grow || temperature < niche.cold + 2 || temperature > niche.hot - 2
                || wind > limit * .9f) return Response.REST;
        return Response.GROW;
    }

    public static boolean canGrow(ServerWorld world, BlockPos pos, BlockState state) {
        if (world.getRegistryKey() != AlkimiCraft.WORLD_KEY) return true;
        return stress(state) == 0 && growthWeather(world, pos, state, AshWind.strength(world, pos));
    }

    // Pioneers also need this exact wind reading for their species-specific checks.
    static boolean canGrow(ServerWorld world, BlockPos pos, BlockState state, float wind) {
        return world.getRegistryKey() != AlkimiCraft.WORLD_KEY
                || stress(state) == 0 && growthWeather(world, pos, state, wind);
    }

    private static boolean growthWeather(ServerWorld world, BlockPos pos, BlockState state, float wind) {
        var air = DryClimate.get(world).report(world, pos);
        return response(world, pos, state, air, world.getTimeOfDay(), wind) == Response.GROW;
    }

    /** One health observation per 20 seconds for shoots, 40 for established
     * plants and 80 for woody roots. A passing gust cannot kill healthy plants. */
    public static void observe(ServerWorld world, BlockPos pos, BlockState state, DryClimate.Report air,
                               long day, float wind, Random random) {
        var response = response(world, pos, state, air, day, wind);
        int damage = stress(state);
        if (damage == 0 && response != Response.HARM) return;
        boolean plume = state.isOf(BlockInit.PLUMEGRASS);
        if (response == Response.HARM) {
            if (fatal(state, damage, random)) {
                die(world, pos, state);
                return;
            }
            damage = Math.min(8, damage + 1);
        } else {
            damage = Math.max(0, damage - (response == Response.GROW ? 2 : 1));
        }
        var next = state.with(property(state), damage);
        if (plume && response == Response.HARM)
            next = next.with(PlumeDew.BEADS, Math.max(0, state.get(PlumeDew.BEADS) - 1));
        if (next != state) world.setBlockState(pos, next, Block.NOTIFY_LISTENERS);
    }

    private static boolean fatal(BlockState state, int damage, Random random) {
        // Plumes have a shorter, deterministic drought scale. All other plants
        // draw from the random stream only once they have begun to wilt.
        if (state.isOf(BlockInit.PLUMEGRASS)) return damage == 6;
        if (damage < 5) return false;
        float risk = (damage - 4) * (state.getBlock() instanceof WindPioneer ? .025f : .05f);
        return random.nextFloat() < risk;
    }

    private static void die(ServerWorld world, BlockPos pos, BlockState state) {
        // No mature harvest table, spores from daughter colonies, fruit, or wood.
        var remains = Blocks.AIR.getDefaultState();
        if (BrushBarrier.planted(state)) remains = BlockInit.BRUSH_BARRIER.getDefaultState();
        if (state.isOf(BlockInit.POPLAR_ROOT)) remains = PoplarRootBlock.remnant(world, pos);
        if (state.isOf(BlockInit.SPARSE_GRASS_BLOCK)) remains = BlockInit.BARREN_LOAM.getDefaultState();
        if (world.getBlockState(pos) == state && world.setBlockState(pos, remains) && state.isOf(BlockInit.PLUMEGRASS))
            Block.dropStack(world, pos, ItemInit.PLUMEGRASS.getDefaultStack());
    }
}
