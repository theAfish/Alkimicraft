# Local climate and plant health

## Server order

`DryClimate` owns the saved state for The Dry. At the end of a world tick it processes storm exposure first. Every 100 ticks with weather enabled it runs one survey across all player centers. Every 20 ticks it sends each player the local air report and ground rain window. Players can still move through the last surveyed field when the weather cycle is paused.

1. `ClimateSurvey` reads loaded chunks. Each center contributes a 3×3 area for effects and a one-chunk halo for sampling. Overlapping areas share targets. Preserve traversal order when changing accumulation or consuming random numbers.
2. `DryClimate.evolve` reads the previous state for every node before applying changes. Nodes are three blocks apart. `SurfaceClimate` holds the air and cloud budget.
3. `RainInterior` projects clouds through restored ground and canopy. Its 8×8 tiles live for one survey. A barrel can occupy a restored column with zero foliage. Unknown ground must stay distinct from that column. Where nuclei overlap, take the maximum bounded rate.
4. Apply barrel collection, dust collection, ash drift, plant health and plume dew in that order. A plant can die or lose beads during the health pass. Recheck the current block before changing it.

## Choosing a reading

- Use `rainAt(pos)` for ground rain alone. Use `report(world, pos)` for temperature, humidity, rain and cover together. A ground reading still needs the caller's roof or exposure check.
- The saved `showers` arrays contain 16×16 unsigned bytes indexed by `(z & 15) * 16 + (x & 15)`. The 25×25 `RainField` packet uses `(x - firstX) * 25 + (z - firstZ)`. A zero-length rates array clears a dry window. Keep negative coordinates and the two layouts in tests.
- The client samples individual columns for streaks and splashes. Broad weather transitions use smoothed values. The camera, the player's feet and body-height abrasion use different shelter probes.

## Wind direction and strength

`AshWind.forecast(world.getTime())` is stateless. All clients and the server derive the same regional wind from world age. Sleep and changes to the daylight clock leave this timeline intact. Terrain generation keeps its long-term prevailing direction. Elevation, vegetation, water and structures still determine local exposure.

Each 18,000-tick interval retains its original storm start, duration, severity and 360-tick ramps. Each storm has its own heading. Between two storms the forecast takes the shortest turn between successive headings roughly 3,200 ticks apart. Larger turns temporarily reduce wind speed. Smooth variations over seconds add gusts, lulls and small changes of direction. The heading varies less at peak storm strength.

The internal angle starts at +X and increases toward +Z. The operator meter shows the direction of travel clockwise from north. Use circular differences for turns and vector averages for headings. The `WIND_CYCLE` test samples 24 game days, including 32 storms.

Ordinary wind drops to zero under a roof. Blowing grit can enter an open shelter from the side. For a covered sample, `AshStorm` looks for a path to open sky at foot or face height, taking up to 16 horizontal steps through loaded blocks. The search cannot cross diagonal corners, solid walls, closed doors or glass panes. Without a path, exposure is zero. With a path, the same three upwind rays used outdoors measure shelter over the nearest six blocks. Opening or closing a door takes effect on the next measurement.

## Water and dust

The survey checks the sky once above each nearby column of dust nets. Each unlined panel with spare capacity gets one roll at its own height, even below a full or lined panel. The wind component perpendicular to the mesh, local airborne dust, storm intensity and lateral shelter determine its chance. Rain above 1% stops collection. Each panel stores up to four handfuls in its block state. Collecting a handful does not remove a whole climate cell's dust. Lined panels collect fine earth only during an active wind sorting pass.

The Dry currently generates ash flats. ClimateHabitat reads each loaded biome's rainfall, temperature and tags to set its outside supply. The forest and swamp comparisons exercise other registered backgrounds without adding them to world generation. ClimateSurvey measures the shares of grounded tree crowns, shrubs and wetland foliage. The latter two use the climate/shrubs and climate/wetland block tags. Register the plant's age weighting in ClimateSurvey.leaves if a young plant has less foliage.

Shallow foliage shares a finite local supply. A connected stand with multiple rooting depths can build a slower soil store. Wetland foliage needs water or a humid external supply to make use of it. Vapor diffuses between the previous survey's neighbors. Cloud formation removes vapor, and a shower returns a fraction to the soil. These are normalized gameplay reservoirs in an open system. They have no direct conversion to buckets.

Temperature determines the air capacity used for RH. The climate overlay reads this same fraction quantized to one byte. No surface RH value unlocks rain. Surplus in rising air, cloud reserves, the front, canopy and RainInterior all matter. Dust removal depends on sustained filtration and washout. Wind and exposed ground bring dust back. The player's 28-byte air report averages clarity over a 15-block radius on each axis and keeps the local RH. SkyOptics smooths the result on the client. Update both ends of the connection together.

Save format 2 stores soil reserves and clarity. Older cells keep ground and cover. Migration limits obsolete cooling and vapor, preserves active showers and removes excess legacy cloud in dry cells. The next survey rebuilds habitat from terrain.

## Plant rules

`PlantVitality` owns environmental responses, injury and recovery. Keep the saved `stress`, `wind_stress` and `drought` properties and their existing ranges. The staggered scan covers shoots every 4 surveys, established plants every 8 and poplar roots every 16. It also checks plants below the surface heightmap.

`ClimateCrop` owns the natural light gate and age writes. Species own their final-stage soil changes and random draws. `PlantWater` distinguishes the near-root and rock search volumes. Irrigation for health has a separate salt tolerance rule.

Root supply corrects for daytime heating. Root oxygen stress depends on drainage, soil storage and the five faces beside and below the root. Each niche has an upper tolerance. Brief stress can reverse before injury becomes lethal. High air RH alone leaves aerated roots healthy.

For a 5×5 bed, `LoadedChunks.covers` checks at most four loaded chunks. At a missing edge, roots and plume clusters skip unknown columns. Rock lichen stops at the first unknown column or pollutant, whichever it reaches first. Never reuse a load check across ticks.

## Regression checks

With JDK 21 and cached dependencies, run `.\gradlew.bat --offline --max-workers=2 build` from the repository root. The headless Fabric server writes `build/gametest-results.xml`. Start with `rainFieldSeams`, `surveyOverlap`, `rainInteriors`, `weatherScale`, `plantSaveCompatibility`, `cropStages` and `waterAtChunkEdge` when changing this code. Server tests do not validate the final rendered image or sound.

## Calibration reference

RegimeTrial advances the server survey every 100 simulated ticks for six 20-minute days. It starts with mature plots, empty clouds and no deep water at Y64, with local wind fixed at 0.2. Figures below give the final day's low and the highest reading in the run, in percent RH. Each grass bed replaces only the ash directly below its plants. The mixed canopy fixture uses mature foliage over loamy sand to represent columns of poplar, artemisia and grass. Growth time is excluded.

| Center of plot | Previous RH (%) | Current RH (%) | Current wet seconds in 7200 |
| --- | ---: | ---: | ---: |
| Bare ash | 3.4–5.9 | 0.4–0.7 | 0 |
| 8 plumes in a ring | 29.0–50.3 | 4.7–8.2 | 0 |
| 16 plumes | 38.2–66.4 | 5.8–10.1 | 0 |
| 225 plumes | 100–100 | 7.9–13.7 | 0 |
| 961 plumes | — | 8.0–13.8 | 0 |
| 225 grass and shrub columns | 100–100 | 8.6–15.0 | 0 |
| 225 mixed canopy columns | 100–100 | 13.9–22.9 | 75 |

The previous 225-plume center first received rain at 1960 seconds. The new mixed center first received rain at 5400 seconds. Weather and location change these times. With shifting wind, the separate CORE_WIND control had showers at 4595–4670 seconds and again from 8005 seconds. Its central barrel filled while the rim and exterior stayed dry. For the 16-plume bed the largest tested change between adjacent blocks along the east transect fell from 10.2 to 1.47 percentage points. The five-minute sky clearing weight fell from 0.805 to zero. These tests run atmospheric and rendering math headlessly.

For later comparisons see REGIME, OPTICS, HABITAT, WET_ROOTS, CORE_WIND and RAIN_PRESS in build/gametest/logs/latest.log. The first-bowl test repeatedly submits successful shearing inputs and simulates regrowth, so it measures the water budget under active gathering. CAMP_SEARCH uses the actual surface generator on 128 stone-based test chunks per seed. Distances are from the test origin, not a predicted spawn location.
