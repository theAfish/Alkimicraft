# Alkimicraft - Project Oasis

![title-en](https://user-images.githubusercontent.com/85424334/160587665-08f871e2-a43c-4adb-8982-5478d1a17d90.png)

Alkimicraft is a Fabric mod for Minecraft Java Edition **1.21.1**. Travel to **The Dry**, a volcanic wasteland blanketed in charcoal-black ash. Plant reeds to purify sewage, grow artemisia to hold the sand in place, and turn bare rock into soil that can support crops.

## Getting started

Use **Java 21** with Minecraft **1.21.1**. This preview was tested with Fabric Loader **0.18.3** and [Fabric API **0.116.7+1.21.1**](https://modrinth.com/mod/fabric-api/versions?g=1.21.1).

1. Put `alkimicraft-0.1.14-flow+1.21.1.jar` and one copy of Fabric API in your instance's `mods` folder. You can [build the mod from source](#development). The `-sources.jar` contains the source code. The field guide is built in, so Patchouli is optional.
2. For multiplayer, install matching versions of the mod and Fabric API on the client and server.
3. **Start a new Creative world.** Find the Mysterious Cube in the AlkimiCraft tab. You can also use this command with cheats enabled.

```mcfunction
/give @s alkimicraft:the_dry_teleporter
```

Right-click the cube in the Overworld to make a **one-way trip** to The Dry. You arrive above a nearby ash surface with Slow Falling. The cube turns into the **Dry Field Guide**. The cube has no Survival recipe yet. Operators can switch between dimensions with `/fabric_dimension_test`.

**Playing an older version?** The [1.18.2 branch](https://github.com/theAfish/Alkimicraft/tree/legacy/1.18.2) is still available. Upgrading a 1.18.2 save is untested. Keep the original save and mod setup intact and only experiment on a copy. Previously generated terrain stays in place, so you may see sharp changes in elevation where old and new chunks meet.

## Grow your first oasis

Right-click the **Dry Field Guide** to open the index. The left page lists 20 plants across two spreads. On the right, **First water** shows how to get clean water and **Soil** explains how to turn sand into dirt. Click a step to see a drawing and jump to the plants you need.

- Select a plant and click the pictures below it to see how it grows. Look for signs such as gold tips on cindermoss or white plumes on ripe grass. Open **Notes** for planting tips and help with problems like reeds that stop growing. Click the plant beside the arrow to read about it.
- Use the arrows on the left page or the left and right arrow keys to turn pages. **Index** or Backspace takes you back to the catalogue.
- Each guide holds ten seeds, spores or cuttings of each species. Use **Take one** or **Take all** to put them in your inventory. You can browse freely without using any up. Operators can replace a missing book with `/give @s alkimicraft:plant_guide`.

![A patch of ripe cindermoss with gold tips and the sand it uncovers](docs/field-guide/plate.png)

### Workshop Atlas

Choose **Workshop Atlas** on the right page of the index, or press **G** while looking at a workshop block, holding a tool or hovering over a marked item in your inventory. You can change the key under **Controls → Miscellaneous**. The six chapters cover wind sorting, kiln building, pipe making, glassblowing, distillation and potash. See [工坊图谱](docs/workshop-atlas.zh.md) for a guided example.

Drag the model to turn it. **Split** separates the layers and shows the kiln plans with the mouth at the bottom. Press **Space** to pause, use **← →** or the numbered steps to move around, and press **Home** to replay a chapter. Click a linked ingredient to learn how to make it. Right-click or press **Backspace** to retrace your steps. **Esc** returns to the book, inventory or world.

![A glass kiln and its fittings in the Workshop Atlas](docs/field-guide/workshop-en.png)

### Connected colonies

Sow cindermoss close together and watch the little red tufts grow into a carpet. Sand crust spreads along a wet bank, and goldfleck lichen can cover a cave wall or ceiling. Select **Colony** on any of these three pages to see a whole patch at different ages.

You can walk through the plants. Aim at the leaves to check their growth or at the bare ground beside them to plant more.

![Sand crust by water, cindermoss on ash and goldfleck lichen across a rock face](docs/field-guide/colonies.png)

### Life in the Ash

1. Find shelter behind a dune or dig a shallow hollow. Sow **emberbud** on ash. Wind below 30% lets the bud open. A mature plant gives off a little light and halves the wind within five blocks. Sow **cindermoss** on the ash beside it. The mat uncovers sand a little at a time. In calm air an emberbud takes about 2¼ minutes to open. Fresh ash takes about 14 minutes to clean alone or 3½ minutes under an already open bud. Wind slows growth. At conversion the moss can send one daughter onto nearby ash within a bud’s reach. While it grows, dig for sticks and ash, weave stick windbreaks, or expose stone for lichen. Lift the mat with an empty hand when its capsules turn gold. Mature moss yields one spore with a 20% chance of a second. Immature moss yields none.
2. Let the moss clear a patch of ash before planting. Try a 3×3 bed of sunlit sand with **plumegrass** around **artemisia**. The grass needs a breeze. Its mature plumes shelter nearby plants downwind. Leave the white plumes standing to catch mist. Dig ash for sticks. With less dark ash and more plant cover the ground gradually cools and retains moisture.
3. Grow a **desert poplar** in the loamy sand left by mature artemisia. Keep grass around it. No liquid water is needed. Turn logs into planks and slabs. Any standard wooden planks and slabs work. Read these crafting rows from top to bottom, with P for planks, S for slabs, I for a stick and dots for empty slots. Make a vanilla **bowl** with \`P.P/.P.\`, a **press** with \`SSS/.I./PPP\`, a **wooden bucket** with \`S.S/P.P/.P.\` and a **wooden barrel** with \`P.P/P.P/PSP\`. Place the press and insert a bowl or glass bottle. Use one wet tuft per stroke. An empty hand on the upper frame takes the dry fiber or cancels a pending stroke and returns the input. Click the base empty-handed to retrieve the vessel between strokes. Each squeeze yields one dry tuft and one unit of polluted water. Pour three full vessels of 16 units each into the barrel or expand the canopy to catch rain in an uncovered barrel. At 3/3, draw polluted water with the bucket and keep it until the pond is ready.
4. Line a pool with planks, stone, clay or terracotta, cover the lining with one layer of ordinary sand and enclose the water on all four sides. Pour in the sewage. Sow **reeds** on the submerged sand and leave two air blocks above them. The three-block stand purifies the water at its roots. Plant **frostbells** in a sheltered spot under open sky within two blocks of clean water. Pick dew when a droplet appears.

### Store water and irrigate

In The Dry, pouring a bucket onto open, absorbent ground places a normal water source. It flows up to two blocks on level ground and follows drops in the terrain. As the soil absorbs each of the eight units, the water at the landing spot drops one vanilla level. Only a full source can fill a bucket. Existing lakes, water placed on stone and water in other dimensions keep their usual reach.

The whole soil block darkens with moisture. Sand drains quickly, loamy sand and dirt release water more slowly, and fine ash seals after absorbing five units. Watch the remaining three units settle on the ash in the [infiltration trial](docs/irrigation/soak.mp4).

Carry fresh water to a **wooden cistern**. Read the water level on its 12-mark gauge. One bucket or four dew drops add three levels. A water bottle adds one. Draw water with an empty bucket or bottle. In The Dry, fill bottles from a clean barrel or cistern.

Lay a **wooden flume**, **stone channel** or **terracotta channel** next to the cistern on solid ground. Start level with it, then run level or down one block per step. Branch and mix materials freely. Use an empty hand on the cistern to open the gate and watch the channels fill. Each delivery reaches up to 16 segments and waters soil within two blocks for about two minutes. One level supplies four wooden, six stone or eight fired-clay sections. Use the gate again to stop refills. See [荒境的渗水与灌溉](docs/irrigation.zh.md) for recipes and a working layout.

### A camp before the first tree

One stick unlocks ten recipes for the 2×2 grid. Stack two sticks vertically for a post or horizontally for a beam. Two beams side by side make decking. Stack them for a wattle wall. Click the side of a post to extend a beam or screen. Roof panels rise away from you. Put the high edges together for a ridge. See [荒境的枝条营地](docs/branches.zh.md) for all ten patterns and a starter porch.

In The Dry the ochre vane points downwind. Use it empty-handed for a reading. A wattle wall cuts more wind than a lattice does. Face its broad side into the wind and plant within four blocks downwind. The stick rack holds 16 sticks. Hang up to four wet tufts on a drying rack under open sky. They dry in about 15–30 seconds of rainless daylight, faster in a breeze. Both racks empty into free hands. Drying sacrifices the water you could collect with a press.

### A small workshop

These recipes fit the 2×2 inventory grid. See [前期器械与采收](docs/workshop.zh.md) for the Chinese field notes and transplant rules.

| Tool | Top row | Bottom row | Use |
| --- | --- | --- | --- |
| Stone Mortar | Two pebbles | Two pebbles | Pound four pebbles into one gravel. Each stroke makes up to four gravel. |
| Dust Net | Two string | Two sticks | Use drifting ash or a wind vane to face the mesh across the wind. Place more nets on top to extend the screen upward. Keep the top open to the sky. Each panel holds up to four handfuls of ash. |
| Sieve | Two sticks | Two string | Hold right-click over 16 handfuls of ash. When the ash runs out, release and right-click again for one pebble. A stand and a lined net also recover fine earth. |
| Winnowing Stand | Branch beam, string | Two branch posts | A sieve on top lets fine earth fall into the draft. A lined net catches it downwind. Sneak-use the stand empty-handed to turn the openings. |
| Harvest Frame (pair) | Flint, string | Two sticks | Place one end, then aim along the row until the preview shows two ropes. Leave 1–8 spaces between the frames. Placing the second end aligns both. Use either end with an empty hand to pull the blade. |
| Grinding Table | Stone mortar, stick | Two planks | Four pebbles make one gravel. Feed gravel back into the mill to grind it into sand at one for one. Load the top to turn the mill or turn again empty-handed. Each full turn processes up to 16 batches. Take the product from the lower tray. Sneak and use the top with empty hands to reclaim input. Hoppers can supply material from above and collect output below. |

Two dry tufts make one string. Press wet tufts first to save the water. Gravel from the mortar can be placed and dug for flint.

Switch away from the frames or sneak-use a block to cancel the selection. Use a frame on a disconnected end to resume. Look at the mortar for a moment to see its recipe icons. Remaining material and finished products are visible on the grinding table. To inspect a plant or a rain barrel, sneak-use it with both hands empty.

The two frames face each other at the same height. Air and empty brush grids leave the path open. Ripe plumes yield dry or wet fiber and keep their stems and grids. Uprooting ripe grass also gives seeds but removes the stem. For reeds, raise both frames to the height of the third segment. The cutter leaves polluted stands intact until their water is clean.

Wait until cindermoss turns gold to collect spores and one piece of compostable moss. Breaking it with shears gives two pieces. A newly planted desert poplar returns its seed. After it sprouts, dig up the sapling and replant on loamy sand. Desert poplar and star laurel saplings retain growth and stress when transplanted.

### Wind sorting and clay

For your first patch of sand, grow cindermoss beside emberbud or let ochre rosettes weather gravel. Once you have planks, the grinding table can mill gravel into sand. The sieve sorts loose ash for pebbles and fine earth.

1. Place a stand under open sky in The Dry. It lines up with the wind when placed. Put the sieve on top.
2. Look for the tuft blowing **out** of the stand. Place a dust net on the ground immediately against that opening. The net turns to face the stand. Use one dry tuft on the empty net to line it.
3. Aim at the sieve with **16 ash** and hold right-click to load and sift in one go. You can also fill it a few handfuls at a time. Watch the pile shrink as you sift. Release or look away to pause, then hold right-click over the pile to resume. To reclaim an unfinished batch, sneak and right-click the sieve with empty hands.
4. When the ash runs out, release and right-click the sieve to take the pebble. You can keep holding ash or any other item. Each catch adds one measure of fine earth to the brown band on the net. Right-click the lined net to take up to four measures, even while holding ash. Sneak and right-click it with empty hands to take the lining too.

If the band stays put, check the lower screen **before taking the pebble**. Empty a full net, wait for a dry breeze or turn the stand by sneak-clicking it with empty hands. Right-click the **stand** to try again. Taking the pebble from the **sieve** scatters any fine earth still on the screen.

The outlet net catches even an oblique draft. Farther out, dust follows the wind to the first panel in its path. At 25–39% wind the dust reaches one block, at 40–54% two blocks, and at 55–65% three blocks.

Put one measure of fine earth into each input slot of a fresh water barrel. After 30 seconds one water level is spent and one clay ball is ready. Fire it into a brick. For planting, burn sticks in a lit tipi fire and collect the **plant ash** empty-handed.

### Glass and alchemy

See [玻璃窑与蒸馏](docs/glassworks.zh.md) for layer plans, recipes and controls. Make a 3×3 stone bed. Rim it with firebricks, leaving the middle hollow. Face the pot furnace out from the front centre, with an annealing chamber beside it in the same wall. Sneak empty-handed and aim at the furnace to see missing blocks. Add four bricks in a cross around a central flue for glass.

Feed planks or charcoal and light the kiln with a fire plough. Fire a reed-cored pipe or heat an iron ingot, set the hot billet on a stone anvil and hammer it three times. Charge the kiln with glass batch. Gather when gold, use twice in the air, then transfer the hot vessel to the chamber. Clay pipes make bottles. Iron pipes make square flasks.

Sneak and use an empty glass bottle on a flat surface to place it. Add up to three more in the same block. Use empty hands to pick up an individual bottle.

Reheat a square flask in the kiln to bend a retort. Set it on a charcoal-fired sand bath, aim the spout over a second flask and add a full vessel of greywater from the press. Use a glass bottle to draw the distillate. A dish on hot sand evaporates plant ash and a water bottle into potash crystals. For a gentler light, fill a flask with frostbell dew beside a glowing snow lantern.

### From sand to loam

Plant **artemisia** on sunlit sand. When it matures, the sand becomes loamy sand. Plant a **desert poplar** there. In The Dry it needs at least 4% air humidity, at most 43°C, restored ground and plant cover both at least 0.18. The last two track moisture retention indirectly. Try eight tall plumes around the planting spot. At randomTickSpeed 3 and constant suitable light and climate, expect roughly 25 minutes for artemisia to improve sand and another 20 minutes for poplar. Nights and poor weather can extend both. Its roots spread down and out, improving nearby sand one block at a time. Right-click rooted soil with a hoe to remove the roots and keep the loamy sand.

### Start with rock

Dig through the ash to expose a sunny patch of stone and turn to the first page of the guide. Sneak and right-click a pioneer plant with both hands empty to inspect it.

1. Sow **goldfleck lichen spores** on any face of stone, cobblestone, sandstone or yardang rock. In The Dry, open sky lets lichen and rosettes grow slowly even before the first rain. Humidity and wind speed up weathering. Fresh water nearby helps them grow faster. In caves, provide light and clean water within two blocks. Harvest spores when the patch matures. Supported rock turns to gravel, while overhangs and ceilings stay intact. Lift the mature lichen and plant an **ochre rosette** on the gravel to turn it into sand. Once clean water is available, sand crust is another option.
2. Sow **sand crust spores** on gravel or sand. The crust creates loamy sand and can spread to one adjacent block. The new patch won't spread further.
3. Sow **resurrection grass seeds** on loamy sand. Sunlight and fresh water within two blocks let the seedlings turn green. To get flowers, clear any roots beneath the plant and keep a fruiting sea buckthorn bush or a desert poplar log within two blocks. Once the grass blooms, harvest it and plant **fertile beans** in the sandy loam.

Sand crust and resurrection grass wilt without water. Restore the water in time and they recover. Leave them dry for too long and the soil they improved starts to deteriorate.

### Reclaim salty ground

Plant **glasswort** on saline sand. When it turns red, replace nearby sewage with fresh water or let reeds purify it. Wait for the salt crust to disappear before harvesting.

### Water, tools and wildlife

- Plant **reeds** on sand or dirt in one block of sewage. For a new pool in The Dry, put a solid lining beneath the planting layer. Once the reeds reach three blocks tall, give them time to clean the water.
- Fill a **wooden barrel** with water and right-click it with an empty hand. Place barren loam and bone meal in separate input slots to make dirt. Soak pencil plant planks on their own to detoxify them.
- Put a full stack of 64 sticks on a **Packing Table** and click with an empty hand to bundle them. For a **Tipi Fire**, sneak and use four sticks one at a time on dry, solid ash, soil, sand or stone. Break an unlit pile to recover its sticks. Craft a fire plough from two diagonally opposite sticks and use it on the complete pile with clear space above. Lighting consumes one plough.
- Sneak and right-click a **Coppoise** with an empty hand to pick it up. Right-click a block or drop the item to release it.

## Exploring The Dry

The field guide is enough to reach the first clean pool. Dig through ash on a flat stretch to expose stone. Goldfleck lichen can colonize exposed stone. It cannot take root on basalt or blackstone.

New terrain uses one Ash Flats biome. Wind-shaped dunes rise above shallow plains. Basalt mountains have blackstone bands, magma blocks, lava-filled craters and hillside springs. Below the stone roof, caves cut through deepslate and basalt, with lava below Y = -48. No ores, soil, sewage or fresh water generate here. Use a new world to avoid abrupt boundaries with old chunks.

Look for loose ash, ash fungi and cinder sprouts on the surface. Rare **wind organs** and **inverted trees** grow into the ash below. You can also find their seeds by digging unwashed ash blocks in The Dry. Plant them on full, unwashed ash blocks under open sky. See [风琴与倒生树](docs/ash-wonders.zh.md) for growing conditions and preview commands.

Wind organs slow the wind and catch blowing grit for up to six blocks downwind. Look for a cluster of broad folds facing the wind. Several rows offer more shelter, though some air still passes through the slits.

**Excavating roots.** Wind organ and inverted tree veins bind the whole ash block they grow through. Wind can carry away loose ash above it, but the bound layer stays in place. Right-click a marked face with a shovel to recover one block of bound ash and expose the vein. The shovel also removes sand from a buried vein or loam from a poplar side root. Use a pickaxe on veins in stone. Each layer comes off once. The block supporting a crown and the poplar core stay intact. On rooted poplar soil, a hoe clears the roots and leaves the soil. You can also mine a whole block directly.

### Wind and ash storms

Wind usually carries ash east or southeast, but it can turn north, south or back west. Between storms a shift typically takes two to three minutes. Gusts pass in seconds, and the wind tends to drop during a sharp change of direction. Each ash storm settles on a heading. Drifting ash, wind vanes and the tufts on winnowing stands all follow the wind.

Look for low, drifting grains and listen for wind from the upwind side. Walk from open ash into a brush grid or behind a ridge to compare their speed, density and sound. Local shelter slows the drift. Minimal particles and the weather volume setting affect these cues.

**Operator diagnostics in The Dry.** With permission level 2, use `/alkiclimate wind` for arrows in the direction ash travels or `/alkiclimate humidity` for relative humidity. Longer marks mean stronger wind (green to red) or wetter air (ochre to cyan). Nearby labels give percentages. The server samples the loaded 11 by 11 surface around you once a second, within six blocks of your elevation. Use `/alkiclimate off` to stop sampling. F1 only hides the layer. It starts off on each connection. Toggle `/alkiwind` to see where ash is heading, measured clockwise from north (0° north, 90° east, 180° south, 270° west). The meter also compares local and open wind and shows temperature, relative humidity and rain intensity.

**Brushwood barriers.** Fill a 2 by 2 square with sticks. One click places one complete grid. Sow emberbud or cindermoss on ash inside it, or plumegrass or artemisia on sand. Sneak and use the rim with both hands empty to remove the frame while keeping the plant. Lift mature moss to reuse the framed sand. The 3/16-block strips shelter the same height for up to three blocks. A crosswind is less effective and extra rows on the same ray do not multiply the effect. Break the barrier to recover one grid. These are scaled gameplay values.

**Plant health.** In The Dry, a plant can pause growth in marginal conditions. Prolonged exposure beyond its tolerance causes yellowing after two harmful readings and browning after five. Further injury risks death, even at maturity. Improve shelter or root moisture before then. Recovery takes one or two levels off each reading. Young shoots are checked every 20 seconds, established plants every 40 seconds and living poplar roots every 80 seconds while nearby chunks are active and weather cycles are enabled. Dead roots leave the trunk standing. Reed beds retain their existing water requirement.

Emberbud and cindermoss can establish on dry ash, but young emberbuds take wind damage above 50% and growing moss above 70%. Use brush grids while they establish. Plumegrass and artemisia depend on restored soil. Later crops need more vapor or nearby water. Persistent water around the roots can drown even a mature plant. Sand drains better than loam. Humid air alone does not flood roots. Root moisture takes daytime warming into account so an ordinary afternoon drop in relative humidity need not cause drought.

**Mist.** A lone sand block in the ash dries out. Parched plumes stop growing and turn brown. Restore the soil around them before they die. A dead stem leaves one seed and any brush grid in place. Grow four or more tall plumes (age 2 or 3) within two blocks horizontally and one vertically under open sky. At night with at least 6.8% humidity and at most 40°C, each five-second climate sample can advance absorption one stage out of six. Cool humid air improves the odds. Heat and dryness can reverse partial absorption. Hold use on mature plumes with both hands empty for 2 seconds or main-hand shears for 0.6 seconds. Release to cancel. Shears give one extra dry tuft. Saturated heads yield wet fiber and all others yield dry fiber. The stem stays at age 2 and can flower again after 22 seconds under suitable conditions. Two dry fibers make string. Frostbell dew still irrigates clean pools.

**Rain.** Keep grass and shrubs between desert poplars on restored soil. Grass alone shares a shallow moisture supply. A broad, layered canopy with deeper roots can retain and recycle more water over many days. Place an open barrel on restored soil well inside the stand. Damp air extends past the plants, but airborne drops evaporate at exposed edges. Each potential rain core needs two blocks of sheltered ground in all directions, with restored soil and mature foliage around those blocks. The falloff stays inside the restored area. Narrow rows and ash gaps interrupt it. Expanding a stand can bring its old boundary into the rain. Sparse islands contribute less. Soil retention limits how much water the plants can give off. Small beds can support poplars and catch mist without making rain. Rain depends on the surrounding canopy and moisture surplus within a tapered 12-block window on the existing climate grid. Only a small part of that surplus condenses into clouds. A shower drains the cloud, keeping the ground cover intact. More vapor must collect before the next shower. There is no opening timer. Sleeping affects daylight and temperature. The old climate save remains readable. Clearing soil beneath a collector stops its rainfall on the next five-second survey. Cloud moisture and air humidity can linger.

**Collection.** Leave barrels open to the sky. Rain at 15% intensity or more adds one level in three wet observations (about 15 seconds). Drizzle fills more slowly. Glass blocks collection. Checks run every five seconds within one chunk of any player along both axes. Going farther pauses progress. Returning preserves partial levels without awarding water for time away. Disabling the weather cycle pauses both rain collection and moisture absorption.

Dust clears slowly across a wider region as vegetation traps particles and rain washes them out. Storms and bare ground bring more dust. A small patch of grass can stay damp under grey skies.

Each surface patch contributes to a continuous local climate. Shade, sand, moisture, lava, wind, elevation, passing fronts and the day cycle all affect it. Changes persist in the dimension save. Air dries again when vegetation disappears. Precipitation comes from excess moisture as the air cools. The simulation runs near players in loaded terrain and respects `doWeatherCycle`. It leaves biome registry IDs and Overworld weather alone.

**Loose ash and stone.** Dig from above. Unsupported ash falls like sand, including old overhangs as chunks load. A full block yields 1–3 handfuls of ash, a 50% chance of a stick and an independent 25% chance of a pebble. Sneak and use ash to lay a thin layer. Digging it back returns only that handful. Storms can carry an exposed layer from one to three blocks upwind of a brush grid to an empty ash bed one block downwind.

Use a pebble on solid ground. Click the top twice more for a three-course dry stone pile. Break it to recover the pebbles. Put the pile on the windward side of a planting bed or a shallow trench. The low brush grid protects crops at ground level. The taller pile protects your body.

**Foraging.** In newly generated terrain search the east side of ledges for dull gold leaves and small russet caps on trapped litter. Caps can also grow on the flats. Use an empty hand to pick one. A sheltered remnant can fruit once more on a humid night. Breaking the remnant destroys that chance. Neither species spreads or improves the soil. Eating fruit from the guide spends future planting stock.

**Take cover.** A front builds and fades over 90 to 180 seconds about once per 15 minutes. In severe fronts the wind deepens and rust-coloured grit streams past. Get below a lip of ground or behind a three-course pile. A roof stops ordinary wind, but grit can still blow in through open sides. Close the door and seal gaps to keep a shelter free of grit. If a gust snuffs the tinder, move the fire to a hollow or shelter it with an upwind brush grid. You keep all four sticks and the fire plough. Sustained exposure costs up to half a heart per 12 seconds down to two hearts. Wind can push loose sticks, ash, plant ash, string and feathers on the ground. Your inventory stays intact. Adjust **Weather** volume and **Particles** to control the cues.

Use `/alkidust storm` or `/alkidust clear` to preview the weather. Run `/alkidust auto` to resume the natural cycle. Previews affect only your own view and sound and reset when you leave The Dry.

## Development

Set `JAVA_HOME` to your JDK 21 directory. The first build needs internet access to download Gradle, Minecraft and Fabric dependencies. Run these commands from the repository root. On macOS and Linux, replace `.\gradlew.bat` with `./gradlew`.

| Windows PowerShell | Purpose |
| --- | --- |
| `.\gradlew.bat build` | Compile, run the server GameTests and write JARs to `build/libs/` |
| `.\gradlew.bat runClient` | Launch the development client with worlds and settings in `run/` |
| `.\gradlew.bat runGametest` | Run server tests and write results to `build/gametest-results.xml` |
| `.\gradlew.bat runWonderClient` | Check wild growth, preview both species and sow seeds in a new world under `build/wonder-client/`. Requires OpenGL. |
| `.\gradlew.bat runWonderClient -PbranchPreview` | Render a camp in a new save under `build/branch-client/`. Regenerate the models and pixel atlas with `node art/branches.mjs`. |
| `.\gradlew.bat runWonderClient -PsievingPreview` | Test four survival batches through to one clay ball in a new save under `build/sieving-client/`. Compare the net and barrel states in `screenshots/`. |
| `.\gradlew.bat runWonderClient -PglassPreview` | Inspect the kiln, hot glass, flasks and the completed distillation in a disposable world under `build/glass-client/`. |
| `.\gradlew.bat runWonderClient -PbranchPreview -PbranchBenchmark` | Measure frame intervals on the 32×32 deck with 1,024 fixtures. The log records the median, 95th percentile and mean for a 200-tick sample. |
| `./gradlew runSmokeClient -PrealTimeRain` | Observe automated survival in a fresh normal-difficulty world at default tick speed through clean water. The test supplies the entry cube, selects and levels the site, resolves ash loot and crafting, and operates the guide and buckets. |
| `.\gradlew.bat runSmokeClient -PecologyPreview -PbookPreview` | Open the vanilla recipe book in a fresh isolated survival world, toggle the craftable filter, select and craft stick and wood recipes. Screenshots go to `build/ecology-preview/screenshots/book-*.png`. |
| `.\gradlew.bat runSmokeClient -PecologyPreview` | Render the trial plants, tools and barrier in a hidden client under `build/ecology-preview/`. Requires OpenGL. |
| `.\gradlew.bat runSmokeClient` | Create a temporary world in `build/smoke-client/`, enter The Dry, check every field-guide entry and seed withdrawals, grow resurrection grass and play through both sand routes, soot rain and dew collection. Requires a graphical environment. |

The project uses Gradle 9.2.1, Loom 1.14.10 and Yarn 1.21.1+build.3. See [gradle.properties](gradle.properties) for Minecraft, Fabric and mod versions.

- [Original 16-pixel artwork](art/pioneers.mjs) includes the five new species, seeds, cuttings, dew and ash. Regenerate the PNG files with `node art/pioneers.mjs` on Node 22 or later. All textures are included in the mod.
- Generate the shared wood and stone sprites with `node art/branches.mjs` and `node art/workshop.mjs`. Individual machines also use [dust-net.mjs](art/dust-net.mjs), [harvest-frame.mjs](art/harvest-frame.mjs), [harvest.mjs](art/harvest.mjs) and [grinding-table.mjs](art/grinding-table.mjs). The hidden ecology preview saves placement, cutting, mortar and stacked mesh screenshots in `build/ecology-preview/screenshots`.
- The [workshop palette](art/workshop-palette.mjs) keeps brushwood, net cord, dry fibre and earth consistent with the camp. Run `node art/dust-net.mjs`, `node art/sieving.mjs` and `node art/wooden-barrel.mjs` to regenerate the sorting equipment and settling barrel.
- Run `node art/check-faces.mjs` to check for overlapping faces and `node art/check-texels.mjs` to check pixel density on local model elements. Run `node art/check-branches.mjs` to check rack contents and count faces in the benchmark scene.
- Run `node art/colonies.mjs` for the connected edges and `node art/fieldbook.mjs` for the stitched book, field lenses and habitat scenes. The guide and the in-world renderer use the same [connection rules](src/main/java/net/thenotfish/alkimicraft/blocks/MatConnections.java).
- [Registration code](src/main/java/net/thenotfish/alkimicraft/init/) covers blocks, items and other game content.
- [Climate and plant health](docs/climate.md) explains survey order, rain storage, packet layout and regression checks.
- [Data files](src/main/resources/data/alkimicraft/) define the dimension, terrain, vegetation, recipes and loot tables.
- [Tests](src/test/) cover plant growth, soil changes, seed stocks, barrel recipes, inventory limits, packing table persistence, Coppoise data, sewage, reeds, fire and terrain registration. Test entry points are excluded from the release JAR.

### Terrain generation

This port builds on the [original 1.18.2 commit](https://github.com/theAfish/Alkimicraft/commit/34667ba5b456c704faa97d22f799591287ceb81e). The Dry uses a fixed biome and a dedicated noise router for its caves. The surface pass in `AshLandforms` uses `WindRelief` for the dunes and places volcanoes in seeded, chunk-aligned cells. The older desert biomes remain registered for existing saves.

Some prototypes, including the microscope, are still unfinished.

## Screenshots from the original version

![330ade0e35bba057f1231b7462d95aa](https://user-images.githubusercontent.com/85424334/160396726-6214333e-f49a-44df-a4be-c2010217b0a2.png)
![ad7eb0e626f01656306c1d75d5f0033](https://user-images.githubusercontent.com/85424334/160396772-fe3a9a5b-c782-4f1d-bcd1-11fc83abd11a.png)
![604f8f4fd1f0596177799fc83a05e29](https://user-images.githubusercontent.com/85424334/160396795-96702862-debf-4160-a687-c23e8d7e4362.png)
![82566ee3ab0467ca48ad9f7e9eb4c42](https://user-images.githubusercontent.com/85424334/160396807-58641aea-7b67-4419-8269-b1b2ce86d068.png)
![50f38edbd92e26fddeeae876de109eb](https://user-images.githubusercontent.com/85424334/160396810-909de48e-5b57-4d72-8cf9-dd4e1de41300.png)
![f37bdf88a5b5152148ed6d7b145f778](https://user-images.githubusercontent.com/85424334/160396825-666a05a1-4623-4c92-a793-df371287af6d.png)
![e689ca56f0473d683c349674f5a402c](https://user-images.githubusercontent.com/85424334/160396849-aa5a03b2-03eb-4d4f-accb-f4a1764b3e37.png)

![1887f6f7244156fe7cc620500e590c9](https://user-images.githubusercontent.com/85424334/160396864-a71f3d65-75df-4edd-a456-0b7550a93ef4.png)
![cdc6c99eb8389ffcc21469ed0394f12](https://user-images.githubusercontent.com/85424334/160396897-23267c0d-748e-4b36-b211-54464608931b.png)
![52cd91e11553dfbc67c440e68fab2be](https://user-images.githubusercontent.com/85424334/160396910-163f72bd-870e-42a7-82bf-bfffe073f8bd.png)
![df6921a5de98ed31dd6aa43d592535e](https://user-images.githubusercontent.com/85424334/160396920-5ff5932f-64e4-4c6e-b159-16b24b30c0ee.png)
![bf0dd0a38fd84875f3ed76aee363838](https://user-images.githubusercontent.com/85424334/160396936-916f4af0-9444-46cf-b1b8-93ca5b44250b.png)
![68592b6ae948dd9670f4c92695b96dc](https://user-images.githubusercontent.com/85424334/160396946-260dc677-3dfa-4882-b80a-1155462c9957.png)
![c91726bf98c405b7af5d3eb2f029ce7](https://user-images.githubusercontent.com/85424334/160396957-158c98f9-a79c-447b-8bf3-38cc60ba1031.png)

![aa](https://user-images.githubusercontent.com/85424334/161234333-9f5b043d-46b1-4553-b1c8-2db039f283ac.png)
