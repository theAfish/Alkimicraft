# Alkimicraft - Project Oasis

![title-en](https://user-images.githubusercontent.com/85424334/160587665-08f871e2-a43c-4adb-8982-5478d1a17d90.png)

Alkimicraft is a Fabric mod for Minecraft Java Edition **1.21.1**. Travel to **The Dry**, a volcanic wasteland blanketed in charcoal-black ash. Plant reeds to purify sewage, grow artemisia to hold the sand in place, and turn bare rock into soil that can support crops.

## Getting started

Use **Java 21** with Minecraft **1.21.1**. This preview was tested with Fabric Loader **0.18.3** and [Fabric API **0.116.7+1.21.1**](https://modrinth.com/mod/fabric-api/versions?g=1.21.1).

1. Put `alkimicraft-0.1.2+1.21.1.jar` and one copy of Fabric API in your instance's `mods` folder. You can [build the mod from source](#development). The `-sources.jar` contains the source code. The field guide is built in, so Patchouli is optional.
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

### Connected colonies

Sow cindermoss close together and watch the little red tufts grow into a carpet. Sand crust spreads along a wet bank, and goldfleck lichen can cover a cave wall or ceiling. Select **Colony** on any of these three pages to see a whole patch at different ages.

You can walk through the plants. Aim at the leaves to check their growth or at the bare ground beside them to plant more.

![Sand crust by water, cindermoss on ash and goldfleck lichen across a rock face](docs/field-guide/colonies.png)

### Life in the Ash

1. Find shelter behind a dune or dig a shallow hollow. Sow **emberbud** on ash. Wind below 30% lets the bud open. A mature plant gives off a little light and halves the wind within five blocks. Sow **cindermoss** on the ash beside it. The mat uncovers sand a little at a time. Near an open emberbud it works twice as fast and sends a daughter colony towards warmth. Lift the mat with an empty hand when its capsules turn gold.
2. Grow **plumegrass** and **artemisia** together in sunlit sand. The grass needs a breeze. Its mature plumes shelter nearby plants downwind. Cut the stalks by hand for sticks, or leave them standing. With less dark ash and more plant cover the ground gradually cools and retains moisture.
3. Dig ash for sticks and plant ash. In the 2×2 inventory grid, combine one plant ash with three sticks for a **wooden barrel**, or with two sticks for a **wooden bucket**. Grow eight plumegrass in a ring of sunlit sand. Leave the white plumes standing. Sneak and use an empty hand to check the beads. Once they turn gold, right-click to collect soot dew. Use two drops per level on the barrel. At 3/3, use the bucket to draw polluted water. Dig one block down, turn the floor to sand with moss and pour the bucket into the pit. Sand alone cannot catch rain.
4. Sow **reeds** in the polluted water by aiming at the sand below it. Leave two air blocks above. The three-block stand purifies the water at its roots. Nearby **frostbells** can now take root on clean sand or loam. Shelter them under open sky. Pick dew at night or later when a droplet is visible. Use four drops on the floor of a second sand basin to irrigate another site.

### From sand to loam

Plant **artemisia** on sunlit sand. When it matures, the sand becomes loamy sand. Plant a **desert poplar** there. Its roots spread down and out, improving nearby sand one block at a time. Right-click rooted soil with a hoe to remove the roots and keep the loamy sand.

### Start with rock

Dig through the ash to expose a sunny patch of stone and turn to the first page of the guide. Right-click a plant with an empty hand to see what it needs.

1. Sow **goldfleck lichen spores** on any face of stone, cobblestone, sandstone or yardang rock. In The Dry, open sky lets lichen and rosettes grow slowly even before the first rain. Humidity and wind speed up weathering. Fresh water nearby helps them grow faster. In caves, provide light and clean water within two blocks. Harvest spores when the patch matures. Supported rock turns to gravel, while overhangs and ceilings stay intact. Lift the mature lichen and plant an **ochre rosette** on the gravel to turn it into sand. Once clean water is available, sand crust is another option.
2. Sow **sand crust spores** on gravel or sand. The crust creates loamy sand and can spread to one adjacent block. The new patch won't spread further.
3. Sow **resurrection grass seeds** on loamy sand. Sunlight and fresh water within two blocks let the seedlings turn green. To get flowers, clear any roots beneath the plant and keep a fruiting sea buckthorn bush or a desert poplar log within two blocks. Once the grass blooms, harvest it and plant **fertile beans** in the sandy loam.

Sand crust and resurrection grass wilt without water. Restore the water in time and they recover. Leave them dry for too long and the soil they improved starts to deteriorate.

### Reclaim salty ground

Plant **glasswort** on saline sand. When it turns red, replace nearby sewage with fresh water or let reeds purify it. Wait for the salt crust to disappear before harvesting.

### Water, tools and wildlife

- Plant **reeds** in one block of sewage over sand or dirt. Once they reach three blocks tall, give them time to clean the water.
- Fill a **wooden barrel** with water and right-click it with an empty hand. Place barren loam and bone meal in separate input slots to make dirt. Soak pencil plant planks on their own to detoxify them.
- Put a full stack of 64 sticks on a **Packing Table** and click with an empty hand to bundle them. Four sticks make a **Tipi Fire**.
- Sneak and right-click a **Coppoise** with an empty hand to pick it up. Right-click a block or drop the item to release it.

## Exploring The Dry

The field guide is enough to reach the first clean pool. Dig through ash on a flat stretch to expose stone. Goldfleck lichen can colonize exposed stone. It cannot take root on basalt or blackstone.

New terrain uses one Ash Flats biome. Wind-shaped dunes rise above shallow plains. Basalt mountains have blackstone bands, magma blocks, lava-filled craters and hillside springs. Below the stone roof, caves cut through deepslate and basalt, with lava below Y = -48. No ores, soil, vegetation, sewage or fresh water generate here. Use a new world to avoid abrupt boundaries with old chunks.

### Wind and ash storms

Toggle `/alkiwind` in The Dry to compare wind at your feet with open ground at the same elevation. The angle is measured south of east in the direction the ash travels. Wind strengthens at higher elevations. Try standing just east of a two-block-high wall, then walking away from it. The wind samples up to ten blocks upwind and falls to zero under a solid roof. The meter also shows local temperature, relative humidity and rain intensity. These are game readings. Visual previews leave actual weather intact.

**Dew.** Grow at least four tall plumes (age 2 or 3) within two blocks horizontally and one vertically under open sky. A mature plume holds one drop. At 35% humidity and at most 40°C, it fills in six observations, or three at 60% and 33°C or cooler. Heat or dryness evaporates unfinished beads. Harvesting leaves roots that must regrow. Early cutting gives sticks. Soot dew goes in the barrel. Frostbell dew still irrigates clean pools.

**Rain.** Expand toward a dense 7×7 patch on restored ground. A 9×9 patch is more reliable. Sparse islands contribute less. Local cooling and humidity build first. Rain depends on the surrounding canopy and moisture surplus within a tapered 12-block window on the existing climate grid. There is no opening timer. Sleeping affects daylight and temperature. The old climate save remains readable. Allow residual rain to fade after clearing land.

**Collection.** Leave barrels open to the sky. Rain at 15% intensity or more adds one level in three wet observations (about 15 seconds). Drizzle fills more slowly. Glass blocks collection. Checks run every five seconds within one chunk of any player along both axes. Going farther pauses progress. Returning preserves partial levels without awarding water for time away. Disabling the weather cycle pauses both rain collection and bead formation.

Each surface patch contributes to a continuous local climate. Shade, sand, moisture, lava, wind, elevation, passing fronts and the day cycle all affect it. Changes persist in the dimension save. Air dries again when vegetation disappears. Precipitation comes from excess moisture as the air cools. The simulation runs near players in loaded terrain and respects `doWeatherCycle`. It leaves biome registry IDs and Overworld weather alone.

A storm builds and fades over 90 to 180 seconds once every 15 minutes of play. Sleeping won't skip it. Head indoors or underground for shelter. Adjust **Weather** volume to control the wind or set **Particles** to **Minimal** to hide blowing ash.

Use `/alkidust storm` or `/alkidust clear` to preview the weather. Run `/alkidust auto` to resume the natural cycle. Previews affect only your own view and sound and reset when you leave The Dry.

## Development

Set `JAVA_HOME` to your JDK 21 directory. The first build needs internet access to download Gradle, Minecraft and Fabric dependencies. Run these commands from the repository root. On macOS and Linux, replace `.\gradlew.bat` with `./gradlew`.

| Windows PowerShell | Purpose |
| --- | --- |
| `.\gradlew.bat build` | Compile, run the server GameTests and write JARs to `build/libs/` |
| `.\gradlew.bat runClient` | Launch the development client with worlds and settings in `run/` |
| `.\gradlew.bat runGametest` | Run server tests and write results to `build/gametest-results.xml` |
| `./gradlew runSmokeClient -PrealTimeRain` | Observe automated survival in a fresh normal-difficulty world at default tick speed through clean water. The test supplies the entry cube, selects and levels the site, resolves ash loot and crafting, and operates the guide and buckets. |
| `.\gradlew.bat runSmokeClient` | Create a temporary world in `build/smoke-client/`, enter The Dry, check every field-guide entry and seed withdrawals, grow resurrection grass and play through both sand routes, soot rain and dew collection. Requires a graphical environment. |

The project uses Gradle 9.2.1, Loom 1.14.10 and Yarn 1.21.1+build.3. See [gradle.properties](gradle.properties) for Minecraft, Fabric and mod versions.

- [Original 16-pixel artwork](art/pioneers.mjs) includes the five new species, seeds, cuttings, dew and ash. Regenerate the PNG files with `node art/pioneers.mjs` on Node 22 or later. All textures are included in the mod.
- Run `node art/colonies.mjs` for the connected edges and `node art/fieldbook.mjs` for the stitched book, field lenses and habitat scenes. The guide and the in-world renderer use the same [connection rules](src/main/java/net/thenotfish/alkimicraft/blocks/MatConnections.java).
- [Registration code](src/main/java/net/thenotfish/alkimicraft/init/) covers blocks, items and other game content.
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
