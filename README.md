# Create Electrolysis Basin

机械动力（Create）附属模组，围绕电解槽展开。NeoForge 1.21.1 / Java 21。

## 版本组合

版本号取自 `C:\Projects\rationality`，那套组合在本机已经验证过可以互相加载。

| 项目 | 版本 |
| --- | --- |
| Minecraft | 1.21.1 |
| NeoForge | 21.1.251 |
| Gradle | 9.5.0（wrapper） |
| ModDevGradle | 2.0.141 |
| Parchment | 2024.11.17 |
| Create | 6.0.10-280 |
| Ponder | 1.0.82 |
| Flywheel | 1.0.6 |
| Registrate | MC1.21-1.3.0+67 |
| JEI | 19.27.0.340 |
| Create: Power Grid（交错电网） | 0.6.2（Modrinth 文件 id `jCkPHjmP`） |
| Architectury API | 13.0.8+neoforge |
| Create Crafted Beginning（机巧新生） | 0.2.1（mavenLocal，运行时要求 0.2.0+） |

## 依赖说明

- **Create**：`transitive = false` 引入本体，Ponder / Flywheel / Registrate 三个前置在 `build.gradle` 里单独写死版本，避免 POM 拽来旧版本。
- **JEI**：编译期只挂 `-api`，运行期挂完整包。`neoforge.mods.toml` 里声明为 `optional`（缺了 JEI 也能进游戏，只是没有配方界面）。
- **Create: Power Grid**：`powergrid` 是模组 id，硬依赖，版本区间 `[0.6.2,)`。它自己要求 Create `[6.0.9,6.1.0)`，当前 Create 6.0.10 正好落在区间内。
- Power Grid 的 maven 版本号必须写 Modrinth 文件 id `jCkPHjmP`：用 `0.6.2` 会解析到 Forge / 1.20.1 的那个包，dev 环境里起不来。
- **Create Crafted Beginning（机巧新生）**：提供气体系统（电解产物的载体），硬依赖。本地开发版发布在 `~/.m2`，所以 `repositories` 里开了 `mavenLocal()`；换机器时需要先在 CCB 工程里跑 `publishToMavenLocal`。

## 命令

```bash
./gradlew build          # 构建，产物在 build/libs/
./gradlew runClient      # 开发客户端
./gradlew runServer      # 开发服务端
./gradlew runData        # 数据生成，输出到 src/generated/resources/
./gradlew runGameTestServer
```

## 目录

```
src/main/java/com/chemiofitor/create/electrolysisbasin/
  CreateElectrolysisBasin.java          -- 主类：Registrate、能力、配方类型注册
  content/basin/
    ElectrolysisBasinBlock.java         -- 方块：借用 Basin 外形，IAcceptConnector 接电
    ElectrolysisBasinBlockEntity.java   -- 储液/储气/库存、电路、配方、电荷、护目镜
    ElectrolysisWire.java               -- 带分解电压的非线性元件
  recipe/                                -- 电解配方（继承 CCB 的 GasProcessingRecipe）
  index/                                 -- 方块/方块实体/标签页/气体/气体标签
src/main/resources/              -- 手感资源：blockstate、物品模型、掉落物、语言
src/main/templates/META-INF/
  neoforge.mods.toml             -- 模板，构建时用 gradle.properties 的版本号展开
src/generated/resources/         -- runData 输出（尚未接入数据生成）
```

## 两种机器

| 机器 | 过热温度 | 储罐 | 接线 |
| --- | --- | --- | --- |
| 电解工作盆 | 250 °C | 2000 mB / 3000 L | 自带两个接线柱，也可用设备接线器 |
| 耐热电解工作盆 | 800 °C（升温更慢） | 2000 mB / 3000 L | 只能用设备接线器（没有接线柱） |

热学与产量参数在 `config/electrolysisbasin-server.toml` 里按机器分节配置：过热点、热质量、散热系数、产量倍率、烈焰人燃烧室的加热功率。

## 怎么在游戏里试

1. `./gradlew runClient`，创造模式物品栏里找"机械动力：电解工作盆"；
2. 放下后往盆里倒水（桶右键），或用管道灌 250 mB 以上；
3. 把导线接到盆两侧的**接线柱（Pin）**上，或用 Power Grid 的"设备接线器"贴水平面，接 8–16 V 直流电；
   （本模组不再自带气体与示例配方，工艺配方由配套内容模组或数据包提供，见 `docs/kubejs-example.js`）
4. 盆口敞着时气体直接逸散；要收集气体就在上方盖一个满碰撞箱方块，或放标签里的气密设备（气密泵、气密管道）。封口后气体进罐（3×1000 L @ 1 atm），罐满且封口会堵塞；
5. 实际电压 / 电流 / 温度用交错电网的电压表、电流表、温度计测；护目镜只看配方参数、状态和内容物。

## KubeJS 支持

装了 KubeJS 时，可以用脚本添加电解配方（jar 里的 `kubejs.plugins.txt` 负责发现插件，缺 KubeJS 时不影响游戏）：

```js
ServerEvents.recipes(event => {
    event.recipes.electrolysisbasin.electrolysis(
        [Fluid.of('minecraft:water', 250)],                     // 输入：物品 / 流体混放
        [CCBGas.of('createcraftedbeginning:steam', 500),           // 产出气体
         CCBGas.of('createcraftedbeginning:moist_air', 250)],
        6.0,    // 分解电压 E0（V）
        3.0,    // 槽电阻 R（Ω）
        48.25   // 每批所需电荷（C）
    ).id('electrolysisbasin:water_electrolysis')
})
```

- 气体用机巧新生自己的 `CCBGas.of(id, 数量)`（本模组也注册了一个等价的 `EBGas` 别名）
- 物品产物：`.results([Item.of('minecraft:copper_ingot', 2)])`
- 气体原料：`.gasInputs([CCBGas.of('minecraft:...', 100)])`
- 完整示例见 [docs/kubejs-example.js](docs/kubejs-example.js)

## 发布（GitHub Actions）

.github/workflows/publish.yml 会在推送 * tag（或手动触发）时构建并上传到 CurseForge、Modrinth 和 GitHub Release，用的是 [mc-publish](https://github.com/Kir-Antipov/mc-publish)。

在仓库 **Settings → Secrets and variables → Actions** 里配置：

| 名称 | 类型 | 说明 |
| --- | --- | --- |
| CURSEFORGE_TOKEN | Secret | CurseForge API Token（[console.curseforge.com](https://console.curseforge.com/) → API Tokens） |
| CURSEFORGE_PROJECT_ID | Variable | CurseForge 项目的数字 ID |
| MODRINTH_TOKEN | Secret（可选） | Modrinth Token（Settings → Authorization tokens） |
| MODRINTH_PROJECT_ID | Variable（可选） | Modrinth 项目 ID |
| CCB_JAR_URL | Secret（可选） | 机巧新生 0.2.1 的 jar 直链，CI 会把它装进 mavenLocal |

注意：

- CurseForge / Modrinth 的项目要先手动创建并通过首个文件审核，CI 只负责后续版本；
- CI 没有开发机上的 mavenLocal()，所以机巧新生需要发布到公开 Maven（推荐），或者用 CCB_JAR_URL 指向一个可下载的 jar；
- token 只放在仓库的 Secrets 里，不要写进仓库文件或聊天记录。

## 文档

- [当前架构](docs/architecture.md) —— 分层、数据流、状态与扩展点。
- [配方接入 / API 声明](docs/api-integration.md) —— 配方 JSON 字段、匹配规则、KubeJS 写法。
- [配置使用指南](docs/configuration.md) —— 热学与产量参数的调整方法与公式。 —— 分层、数据流、状态与扩展点。
- [电解工作盆设计稿](docs/electrolysis-basin-design.md) —— 方块形态、电学模型（分解电压 + 槽电阻的非线性元件）、配方格式、数值与实现计划。
- [商店页文案](docs/store-listing.md) —— CurseForge / Modrinth 用的 Summary 与 Description（中英）。
- [KubeJS 配方示例](docs/kubejs-example.js)
- [更新日志](CHANGELOG.md)

## 已知提示

- 开发环境启动时 Power Grid 会报 `Native backend failed to load`：它自带的原生求解器不会打进 dev 环境，自动退回 Java 求解器，功能正常。
- 所有依赖版本都写在 `gradle.properties`，改版本只改那一处。
