# Alkimicraft - Project Oasis

![title-en](https://user-images.githubusercontent.com/85424334/160587665-08f871e2-a43c-4adb-8982-5478d1a17d90.png)

## 1.21.1 试玩版

炼造工艺以荒漠生态为主题。带着神秘立方体进入 The Dry，在沙地上种植白沙蒿，用芦苇净化污水，再用木桶改良土壤。

### 荒境地貌与土壤

建议在新存档体验新版 The Dry。旧存档可能沿用原来的群系分布，已生成的土地不会被清除。主世界仍保留原版土壤。

进入荒境后，可以沿着飞沙的方向辨认两种地貌。

- **贫瘠沙漠**有横向延伸的弯曲沙脊，迎风坡长而缓，背风坡短而陡，沙丘之间留有平沙地。用 `/locate biome alkimicraft:barren_desert` 寻找。
- **雅丹地貌**的腹地有成片的粉砂岩和钙质砂岩长垄，宽厚的一端迎风，向下风方向逐渐收窄，垄间是可以通行的风蚀沟。走向外围时，岩垄逐渐缩短、变矮，散落的残丘间偶尔能看到下部被掏蚀的蘑菇石。雅丹沿用原风蚀地的 ID，用 `/locate biome alkimicraft:wind_erosion_land` 寻找。

荒境还有戈壁、岩石荒漠、贫瘠恶地、干涸海盆、干涸盐滩、灰烬荒原、焦木林和破碎熔岩平原，深处有玄武岩洞穴。

荒境不自然生成清水、冰雪、泥土或改良土。污水湖仍会生成，玩家可以用芦苇净化污水，也可以用桶放水。先用白沙蒿把普通沙子改良成壤质沙土，再播种胡杨。胡杨长成后会向下和四周逐格固沙，用锄去根即可保留改良后的壤质沙土。

荒境常有浮尘，每 15 分钟游戏时间内会出现一次约 90 至 180 秒的沙尘暴。风沙会逐渐增强并消退，地下和屋内的影响较小。天气跟随世界运行时间，睡觉不会跳过沙尘暴。风声受“天气”音量控制，粒子设为“最少”可以关闭飞沙。

在荒境中输入 `/alkidust storm` 可预览沙尘暴，`/alkidust clear` 可预览平时的天空，`/alkidust auto` 恢复自然变化。预览仅影响自己的画面和声音，离开荒境后自动重置。

### 安装和试玩

1. 创建 Minecraft Java 版 **1.21.1** 的 Fabric 实例，使用 **Java 21**。本版使用 Fabric Loader **0.18.3** 和 Fabric API **0.116.7+1.21.1** 测试。
2. 将 `alkimicraft-0.1.0+1.21.1.jar` 和对应的 [Fabric API](https://modrinth.com/mod/fabric-api/versions?g=1.21.1) 放进该实例的 `mods` 目录。已有相同依赖时只保留一份。`-sources.jar` 用于阅读源码。
3. 荒境植物图鉴已内置，无需安装 Patchouli。联机时请在两端保持模组与依赖一致。
4. **先建一个新的创造模式世界**。打开“炼造工艺”与“炼造工艺：种子”物品栏，或在启用命令时执行下面的指令。

```mcfunction
/give @s alkimicraft:the_dry_teleporter
```

在主世界手持神秘立方体右键即可单向进入 The Dry。传送保留水平坐标，到达后给予缓降，立方体变为荒境植物图鉴。管理员可以执行 `/fabric_dimension_test` 在主世界与 The Dry 之间切换。当前没有立方体的生存合成配方。

右键打开图鉴，首页列出土壤升级步骤。点击左侧的植物查看生境、特性和种子库存，点击“土壤升级”返回首页。每本图鉴有 15 种种子，点击左页底部翻页，每种初始 10 枚，可单取或取出全部余量。库存跟随图鉴，背包放不下的种子会留在书中。旧存档可用 `/give @s alkimicraft:plant_guide` 补领。

### 从石头到能种豆的土

从图鉴第二页取裂岩衣和沙壳藻的孢子、盐角草和复苏草的种子，挑个向阳的地方播种。空手右键植株，就能看出它还缺什么。

1. 在清水边的石头或圆石上种裂岩衣。等石头变成沙砾，采下岩衣。
2. 在沙砾或沙子上种沙壳藻。成熟后，脚下会变成壤质沙土。它最多向旁边蔓延一格。
3. 在壤质沙土上撒复苏草种子。两格内有清水，晒到太阳就能发芽。要让它开花，脚下不能有树根，两格内还得有结果的沙棘或胡杨原木。等草开花，采下后就能种富饶豆了。

沙壳藻和复苏草缺水会慢慢枯萎。及时补水还能救回来，拖得太久，刚养好的土也会变差。

碰上盐壳沙，可以先种盐角草。等草长红了，把附近的污水换成清水，或用芦苇净化。盐壳褪去后再采收。

### 可以尝试的玩法

- 将白沙蒿种在光照充足的沙地上，等待自然成熟，观察脚下的沙子变成壤质沙土。
- 在一格深的污水中种下芦苇，长到三格高后等待净化。底部可用泥土或沙子。
- 给木桶加水，空手右键打开。把贫瘠壤土和骨粉分开放入输入格，可得到泥土。单独放入绿玉树木板可去毒。
- 在打包台上放一整组 64 根木棍，再空手点击打包。用四根木棍还能合成小火堆。
- 空手潜行右键铜龟子即可抱起，右键方块或丢出物品可放回。

### 继续开发

使用 JDK 21，确保 `JAVA_HOME` 指向 JDK 根目录。首次构建需要联网获取 Gradle、Minecraft 和 Fabric 依赖。Windows 在项目根目录运行以下 PowerShell 命令，其他平台用 `./gradlew`。

| 命令 | 用途 |
| --- | --- |
| `.\gradlew.bat build` | 编译、运行 14 项服务端 GameTest 并生成 `build/libs/` 下的发布包 |
| `.\gradlew.bat runClient` | 启动开发客户端，在 `run/` 下保存配置和世界 |
| `.\gradlew.bat runGametest` | 单独运行测试，结果写入 `build/gametest-results.xml` |
| `.\gradlew.bat runSmokeClient` | 在 `build/smoke-client/` 中自动新建临时世界，使用神秘立方体并退出，需要图形环境 |

- 版本号集中在 `gradle.properties`。项目使用 Gradle 9.2.1、Loom 1.14.10 和 Yarn 1.21.1+build.3。
- 注册入口在 `src/main/java/net/thenotfish/alkimicraft/init/`。维度、地形、植被、配方和掉落表在 `src/main/resources/data/alkimicraft/`。
- `src/test/` 只供测试使用，发布包不含测试入口。测试覆盖两种木桶配方、满槽保护、打包台存档、铜龟子数据、污水、芦苇、小火堆和地形注册。
- 本次迁移基于 [1.18.2 原始提交](https://github.com/theAfish/Alkimicraft/commit/34667ba5b456c704faa97d22f799591287ceb81e)。新版用 `worldgen/noise/yardang_fields.json` 的低频噪声把雅丹集中到大片区域。新旧区块交界处可能有高差。
- `worldgen/density_function/wind/weight.json` 按 `dimension/the_dry.json` 中贫瘠沙漠和雅丹的共同外边界平缓地表，Y ≤ 24 保留原有洞穴密度。调整这两个群系的外边界时请同步修改权重。`WindLandforms` 在洞穴雕刻、湖泊和植被之前逐列生成沙丘和岩脊。
- 本版以新世界为测试目标。没有验证 1.18.2 旧存档的跨版本升级，请保留原存档和原模组环境，只在副本上试验。显微镜等原有原型仍待完善。

## 原项目截图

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
