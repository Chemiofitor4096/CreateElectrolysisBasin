# 电解工作盆 · 当前架构

> 这份文档描述**已经实现**的结构（0.1.2 之后的 main 分支），不是设想。
> 设计取舍和历史背景见 [electrolysis-basin-design.md](electrolysis-basin-design.md)。

## 1. 分层

```
Create / Power Grid / CCB / KubeJS
        │
        ├── 方块层      ElectrolysisBasinBlock（交互、形状、接线柱）
        ├── 方块实体层  ElectrolysisBasinBlockEntity（电学、热学、配方、生产、气体）
        ├── 电学元件    ElectrolysisWire（带分解电压的非线性电阻）
        ├── 配方层      ElectrolysisRecipe / Params / Type
        ├── 表现层      ElectrolysisBasinRenderer（液面、物品、气泡）
        ├── 集成层      compat/jei、compat/kubejs、client/ponder
        └── 数据层      EBConfig（服务端配置）、data/（英文语言与 Ponder 文本生成）
```

依赖方向是单向的：集成层依赖方块/配方，方块实体依赖配方与电学元件，没有人反过来依赖 JEI/KubeJS。

## 2. 目录与职责

| 路径 | 职责 |
| --- | --- |
| `CreateElectrolysisBasin` | 模组入口：注册 creative tab、Registrate 监听、气体、方块、方块实体、配方类型、能力、服务端配置 |
| `EBConfig` | 服务端配置：`[heat]` 外热与连续产出开关；`[electrolysis_basin]`、`[refractory_electrolysis_basin]` 各自的过热点/热质量/散热系数/产量倍率 |
| `content/basin/BasinTier` | 两台机器的静态差异：注册名、有无接线柱、储罐容量、默认热学值（客户端读不到 server config 时的兜底） |
| `content/basin/ElectrolysisBasinBlock` | 水平朝向的电力方块；接线柱（仅标准盆）、形状合并、桶交互、掉落物入盆 |
| `content/basin/ElectrolysisBasinBlockEntity` | 全部运行时逻辑，见第 3 节 |
| `content/basin/ElectrolysisWire` | 接入交错电网 MNA 求解器的非线性元件 |
| `content/basin/ElectrolysisBasinRenderer` | 液面、盆内物品、气泡 |
| `recipe/ElectrolysisRecipe` | 继承 CCB 的 `GasProcessingRecipe`，补充电学与温度字段 |
| `recipe/ElectrolysisRecipeParams` | `voltage` / `resistance` / `charge` / `min_temperature` 的 codec 与 stream codec |
| `recipe/ElectrolysisRecipeType` | `electrolysisbasin:electrolysis` 类型与序列化器；`FARADAY_PER_MOLE = 96.485` |
| `index/*` | Registrate 条目：两个方块、一个方块实体类型、三种气体、`gas_seals` 标签、语言助手 |
| `compat/jei/*` | 电解分类、按温度切换的动态盆、双催化剂 |
| `compat/kubejs/*` | 配方组件与 schema、`EBGas` 绑定、接收 CCB 的 `CCBGas` |
| `client/*` | 客户端初始化与 Ponder 插件/场景/分组 |
| `data/*` | `GatherDataEvent` 入口 + 英文语言生成（含 Ponder 文本） |

## 3. 运行时数据流

```
交错电网格 solve()
   │
   ├─ ElectrolysisWire（E0=R 来自 currentRecipe）
   │        │ electricalTick()
   │        ▼
   │   cell.setCell(E0, R, recipe != null)
   │        │
   │        ├─ U / I / P → displayVoltage / displayCurrent / displayPower
   │        ▼
   │   ThermalBehaviour：I²R 功率 + 烈焰人燃烧室注入的功率
   │        │
   │        ▼
   │   温度 → displayTemperature；低于 min_temperature 时 displayCold
   │
   └─ 服务端 tick（每 tick）
         1. canVent() → 敞口时排空输出气罐存量（每 10 tick）
         2. applyExternalHeat()
         3. 每 10 tick refreshRecipe()
         4. cell.setCell(...)，更新温度与 displayCold
         5. produceContinuously() 或 produceBatched()
         6. 每 10 tick flushVent() + sendData()
```

`refreshRecipe()` 的匹配顺序：

1. 按 `electrolysisbasin:electrolysis` 遍历所有配方；
2. `matchesInputs`：物品够、流体够且**输入罐里没有多余流体**、气体同理、`required_heat` 满足；
3. 在匹配的里取 **`voltage` 最高**的一条；
4. 配方变化时 `progress = 0` 并重抽本批物品产物。

`produceContinuously()`：

```
delta = |I| × 0.05 × outputScale / charge
while (delta > 0) {
    step = min(delta, 1 - progress)
    produceFraction(step)            // 整数增量、容量检查、扣料、产出
    progress += step; delta -= step
    if (progress >= 1) { progress = 0; rollBatch() }
}
```

- 产物/原料用 `floor(to × 量) − floor(from × 量)` 得到整数增量；
- 每小段都先模拟输出容量，放不下就整段暂停并置 `outputBlocked`；
- 气体敞口时走 `GasReleaseService`（攒 10 tick 再排，避免音效刷屏）；封口时进罐，装不下的部分也排掉；
- 整批模式（`continuousOutput = false`）走旧的 `tryProcess`。

## 4. 状态与持久化

| 状态 | 位置 | 同步方式 |
| --- | --- | --- |
| 输入/输出物品 | `SmartInventory` ×2（各 9 格） | Create 的行为同步 |
| 输入/输出流体 | `SmartFluidTankBehaviour` ×2（容量来自档位） | 同上 |
| 输入/输出气体 | `SmartGasTankBehaviour` ×2（3 罐，体积来自档位） | CCB 的同步 |
| 批次进度 `progress` | 方块实体字段 | 只存 NBT，不同步 |
| 本批物品产物 | `batchItemResults`（概率产物每批重抽） | 不持久化，读档按当前配方重抽 |
| 展示用字段 | `displayVoltage/Current/Power/Temperature/HasRecipe/Venting/RecipeVoltage/RecipeResistance/RecipeCharge/RecipeMinTemperature/Cold` | 写 NBT（客户端包）每 10 tick `sendData()` |

## 5. 电学模型

`ElectrolysisWire extends AbstractElectricWire implements ISolverHook`：

```
I(U) = 0                    |U| ≤ E0     （G = G_MIN，等价断路）
I(U) = (U − sign(U)·E0) / R  |U| > E0    （G = 1/R，等效电流源 −sign(U)·E0/R）
```

- 奇对称：反接同样电解，只是阴阳极互换；
- `active=false` 时强制断路（没有配方时）；
- 每个求解迭代线性化成「电导 + 等效电流源」，和交错电网自己的元件一致。

## 6. 方块与接线

- 标准盆在构造时 `setTerminalCollection(horizontalNorthTerminals(this, TERMINALS_NORTH, BASIN_BLOCK_SHAPE))`，Pin 坐标来自模型（`[6,8,±1..]`），并自动并入方块形状；
- 耐热盆没有 Pin，只能贴设备接线器；
- `getShape`：有 Pin 时用 ElectricBlock 合并后的形状，否则返回盆体形状；
- `getInteractionShape`：盆体射线形状 ∪ 各 Pin 的包围盒（凸出 1 px 也能点到）；
- `getCollisionShape`：Create 的 `BASIN_COLLISION_SHAPE`。

## 7. 集成层

**JEI**：`EBJEI` 注册一个分类，两个方块都是 catalyst；`ElectrolysisCategory` 画阴影、长箭头、动态盆和底行文字；`min_temperature > 250` 时动态盆换成耐热盆模型。

**KubeJS**：`kubejs.plugins.txt` 声明插件 → `EBKubeJSPlugin` 注册
- 组件：`gas_output`、`gas_ingredient`、`fluid_ingredient`、`processing_output`；
- schema：`ingredients` / `gas_results` / `gas_ingredients` / `results` / `voltage` / `resistance` / `charge` / `min_temperature`；
- 绑定 `EBGas`（等价别名），同时接受 CCB 自己的 `CCBGas`。

**Ponder**：`EBClientSetup` 在客户端初始化时 `PonderIndex.addPlugin`；场景注册在 `EBPonderScenes`，分组在 `EBPonderTags`，结构文件 `assets/electrolysisbasin/ponder/electrolysis_basin.nbt`。

## 8. 数据生成与构建

- `runData` → `EBDataGen` → `EBPonderLangGen`：手写英文键 + `PonderIndex.getLangAccess().provideLang(...)` 导出场景文本；
- Registrate 的数据生成器负责掉落表、挖掘标签（方块状态/模型是空生成器，模型手写）；
- `src/generated/resources` 已加入资源目录并提交到仓库；
- Maven 发布配置指向 Kessoku Tea Time 的 releases 仓库。

## 9. 已知边界与技术债

1. `ElectrolysisBasinBlockEntity` 已 1000+ 行，生产/热学/气体可以拆成独立 helper；
2. 物品原料在**批次结束时**扣（流体/气体按比例），严格质量守恒还差一点；
3. Ponder 只覆盖标准盆，耐热盆与「温度不足」没有分镜；
4. 表现层只有液面、物品和气泡，没有音效和电极发光；
5. `min_temperature > 250` 这个 JEI 阈值是写死的，可以改成按档位配置；
6. 1.0.0 计划移除本模组注册的气体，配方内容交给另一个模组；届时 `gas_seals`、气体能力、配方 schema 都保留，只是不再自带具体气体。
