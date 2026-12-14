# Changelog

所有值得记录的改动都会写在这里。格式参考 [Keep a Changelog](https://keepachangelog.com/)，版本号遵循语义化版本。
All notable changes are documented here. Format follows Keep a Changelog; versions use semantic versioning.

## [0.3.3] — 2026-12-14

### 中文

- **合成配方**：新增标准电解工作盆与耐热电解工作盆的合成配方（铜板 / 铜线圈 / 安山合金 / 工作盆 / 导电机壳；耐热版用气密板 + 黑曜石围绕标准盆）。
- **依赖更新**：开发依赖升到机巧新生 0.2.1，运行时的最低版本要求改为 0.2.0（mods.toml 的 ersionRange）。

### English

- **Crafting recipes**: added recipes for the standard and refractory basins (copper sheets, copper coil, andesite alloy, a Create basin and a conductive casing; the refractory one wraps the standard basin in airtight sheets and obsidian).
- **Dependency update**: development dependency is now Create Crafted Beginning 0.2.1, and the runtime minimum is 0.2.0 (mods.toml ersionRange).

## [0.3.2] — 2026-12-10

### 中文

#### 修复

- **JEI 布局**：输入改成两列向上排列，多个原料不会再顶到配方面板外面（之前第 4 个输入会画在负坐标被裁掉，看起来像"只有气体输出"）；流体产物改成独立的 `OUTPUT` 槽。
- **JEI 数据**：流体产物会被正确解析。之前按 `fluid_results` 写的配方会被静默忽略——Create 6 把物品和流体都放在 `results` 里。

#### 新增

- **KubeJS**：新增 `fluid_results` 配方键，脚本里可用 `.fluidResults([Fluid.of('minecraft:water', 50)])` 追加流体产物；JSON 里 `fluid_results` 和 `results` 两种写法都支持，解码时合并、编码时只写 `results`。

### English

#### Fixed

- **JEI layout**: inputs wrap into two columns so recipes with several ingredients no longer push slots above the panel (the fourth input used to render at a negative Y and get clipped, which looked like "only gas output"); fluid results now get a proper `OUTPUT` slot.
- **JEI data**: fluid results are parsed correctly. Recipes written with `fluid_results` used to be silently ignored, because Create 6 stores items and fluids together in `results`.

#### Added

- **KubeJS**: new `fluid_results` recipe key — `.fluidResults([Fluid.of('minecraft:water', 50)])` appends fluid outputs. Both `fluid_results` and inline fluid entries in `results` work in JSON; they are merged on decode and only `results` is written back.

## [0.3.1] — 2026-12-10

### 中文

- **冷却兼容**：盆正下方放一台处于 CHILLED 状态的旋风人冷却器（机巧新生）时，会按 `[heat] coolingSourceWatts`（默认 30 W）注入负功率降温；温度可以低于环境温度，平衡温度由电功率与冷却功率之差决定，没有固定下限。护目镜显示「冷却中」。

### English

- **Cooling compatibility**: a chilled Breeze Cooler from Create Crafted Beginning placed directly under the basin injects negative power (configurable via `[heat] coolingSourceWatts`, default 30 W). The basin can go below ambient; the equilibrium is ambient minus coolingWatts / dissipationFactor, with no fixed floor. Goggles show "Cooling".

## [0.3.0] — 2026-12-10

走向"最终形态"的一版：机器本身定型，具体工艺内容交给配套模组。

### 中文

#### 新增

- **物品 tooltip**：按住 Shift 展开机器属性——过热点、过热前最大功率、液体与气体容量；「按住 Shift 查看属性」由 Power Grid 的 tooltip 框架提供。
- **Ponder「加热电解」**：新场景演示两台盆、烈焰人燃烧室与工作盆加热器、温度机制；「电解」分组加入耐热盆。

#### 变更

- **耐热盆**：储罐容量与标准盆一致（2×1000 mB / 3×1000 L），热质量从 6 提高到 10，升温明显更慢；平衡温度不变。

#### 移除

- **移除本模组注册的气体**（氢气、氧气、氯气）与对应的 `c:` 气体标签，以及依赖它们的示例配方。
  具体工艺配方改由配套内容模组提供；`electrolysisbasin:gas_seals` 标签、气体储罐与六面气体能力全部保留，配方里的气体仍然可以是机巧新生的任意气体。

### English

#### Added

- **Item tooltip**: hold Shift to expand machine properties — overheat temperature, maximum safe power and fluid/gas capacity; the "Hold [Shift] for Properties" hint comes from Power Grid's tooltip framework.
- **Ponder "Electrolyzing with Heating"**: a new scene showing both basins, the blaze burner and the basin heater, and how temperature works; the refractory basin joins the Electrolysis index tag.

#### Changed

- **Refractory basin**: tank capacity now matches the standard basin (2×1000 mB / 3×1000 L), thermal mass raised from 6 to 10 so it heats up noticeably slower; equilibrium temperature is unchanged.

#### Removed

- **The mod no longer registers its own gases** (hydrogen, oxygen, chlorine) or their `c:` gas tags, and the example recipes that relied on them are gone.
  Processing recipes are provided by the companion content mod; the `electrolysisbasin:gas_seals` tag, gas tanks and six-sided gas capability remain, and recipes can still use any Create Crafted Beginning gas.

## [0.2.0] — 2026-12-06

机器本身的第二个大版本：两台不同工况的机器、连续产出、温度系统、KubeJS 与 JEI 的完善。

### 中文

#### 新增

- **两种机器**：标准电解工作盆（自带两个接线柱，250 °C 过热）与耐热电解工作盆（无接线柱，800 °C 过热，储罐翻倍），共用同一套方块实体逻辑。
- **连续产出**：产量不再攒满一批才出，而是每 tick 按 `|I| × dt` 推进批次进度、按比例补足整数产物与消耗；一 tick 可以跨过多批；进度写入 NBT；可用配置回退到整批产出。
- **温度系统**：配方新增 `min_temperature`，低于它只通流加热、不产出；`I²R` 自热是主要升温手段，盆下方的烈焰人燃烧室可按配置注入额外功率；护目镜提示「温度不足」，JEI 在配方底部标注温度需求。
- **服务端配置** `config/electrolysisbasin-server.toml`：外热功率、连续产出开关，以及按机器分节的过热点、热质量、散热系数和产量倍率。
- **KubeJS 兼容**：`event.recipes.electrolysisbasin.electrolysis(...)`，支持物品/流体/气体原料与产物、电学字段和 `.minTemperature(...)`；气体直接用机巧新生的 `CCBGas.of(...)`，另提供等价别名 `EBGas`。
- **JEI**：两台机器都是配方催化剂；`min_temperature > 250` 的配方显示耐热盆模型。

#### 变更

- 示例配方改为 **1 mB 水 → 2 GU 氢气 + 1 GU 氧气**（`charge` 0.193 C），吞吐量与原来的 250 mB 版本一致。
- 连续模式下原料匹配放宽：输入罐里只要还有 1 单位就继续反应，不再要求凑满一整批。
- 护目镜状态行拆分为「没有电解液 / 气体逸散中 / 输出已满 / 温度不足」四种。
- JEI 底部改为「电解电压 X V 槽电阻 Y Ω」，温度需求用红色单独标出。

#### 修复

- 一 tick 的电荷超过一整批时 `progress` 会溢出、导致反应停在半途（改成按批次循环推进）。
- 旧存档里异常的 `progress` 在读取时归一化。
- 敞口连续排气改为每 10 tick 汇总一次，避免每 tick 播放排气音效。
- 输入罐里存在配方用不上的流体时（例如熔岩 + 水），不再忽略多余流体直接电解。

#### 工程

- 新增 `docs/architecture.md`，记录当前分层、数据流与技术债。
- 配置 Maven 发布到 Kessoku Tea Time 的 releases 仓库。

### English

#### Added

- **Two machines**: the standard Electrolysis Basin (built-in terminals, 250 °C overheat) and the Refractory Electrolysis Basin (no terminals, 800 °C overheat, doubled tanks), sharing one block entity implementation.
- **Continuous production**: progress advances every tick by `|I| × dt`, with integer outputs and inputs topped up proportionally; a single tick may span several batches; progress is persisted; a config option restores batch mode.
- **Temperature**: recipes gained `min_temperature`; below it the basin only conducts and heats without producing. `I²R` self-heating is the main heat source, and a blaze burner underneath can inject extra power; goggles report "Too cold" and JEI shows the requirement under the recipe.
- **Server config** `config/electrolysisbasin-server.toml`: external heat, continuous-output toggle, and per-machine overheat temperature, thermal mass, dissipation factor and output scale.
- **KubeJS compatibility**: `event.recipes.electrolysisbasin.electrolysis(...)` with item/fluid/gas ingredients and results, the electrical fields and `.minTemperature(...)`; gases use Create Crafted Beginning's `CCBGas.of(...)` (an equivalent `EBGas` alias is also provided).
- **JEI**: both machines are registered as catalysts; recipes with `min_temperature > 250` render the refractory model.

#### Changed

- The example recipe is now **1 mB water → 2 GU hydrogen + 1 GU oxygen** (`charge` 0.193 C), same throughput as the previous 250 mB version.
- In continuous mode, input matching only requires at least one unit instead of a full batch.
- Goggle status lines are split into "No matching electrolyte / Gas venting / Output is full / Too cold".
- The JEI footer reads "Cell voltage X V  resistance Y Ω", with the temperature requirement highlighted in red.

#### Fixed

- Progress could overflow when a single tick carried more charge than one batch, stalling the reaction mid-way (now advanced batch by batch).
- Abnormal `progress` values in old saves are normalised on load.
- Continuous venting is batched every 10 ticks to avoid playing the release sound every tick.
- Extra fluids in the input tank (e.g. lava next to water) no longer get ignored while electrolysing the rest.

#### Engineering

- Added `docs/architecture.md` with the current layering, data flow and known debt.
- Maven publishing configured for the Kessoku Tea Time releases repository.

## [0.1.2] — 2026-12-05

### 中文

#### 修复

- `electrolysisbasin:gas_seals` 标签在缺少某个方块时（例如机巧新生 0.1.0 没有 `shaft_driven_airtight_pump`）会整体加载失败，导致气密设备无法封口。标签里的条目现在都标为 `required: false`，缺失的方块会被跳过，其余照常生效。

### English

#### Fixed

- The `electrolysisbasin:gas_seals` tag failed to load entirely when any referenced block was missing (for example Create Crafted Beginning 0.1.0 has no `shaft_driven_airtight_pump`), so airtight devices could not seal the basin. Every entry is now marked `required: false`: missing blocks are skipped and the rest still apply.

## [0.1.1] — 2026-12-05

Ponder 教程、数据生成，以及护目镜状态提示的修正。

Ponder tutorials, data generation, and a fix for the goggles status line.

### 中文

#### 新增

- **Ponder 教程**：新增「用工作盆电解流体」场景（`electrolysis_basin.nbt` 结构 + 分镜）与「电解」索引分组，中英文案齐备。
- **数据生成**：`gradlew runData` 现已可用。英文语言文件（含 Ponder 文本，通过 `PonderIndex.getLangAccess().provideLang` 导出）、掉落物表与 `mineable/pickaxe` 标签改由 datagen 产出，生成物提交在 `src/generated/resources`。

#### 修复

- 护目镜在**没有通电、没有在反应**时也会显示「气体逸散中」——现在只有确实在通流（`|I| > 0.01 A`）且输出未堵塞时才提示。

#### 变更

- `EBBlocks` 的方块状态与物品模型不再交给 Registrate 生成（会按方块 id 找贴图并覆盖自定义模型），改由手写 JSON 提供。
- 掉落物表与挖掘标签从 `src/main/resources` 移出，统一由 datagen 管理，避免同名文件冲突。

### English

#### Added

- **Ponder tutorials**: a new "Electrolyzing Fluids with the Electrolysis Basin" scene (`electrolysis_basin.nbt` structure + storyboard) and an "Electrolysis" index tag, with both Chinese and English text.
- **Data generation**: `gradlew runData` now works. The English language file (including Ponder text, exported via `PonderIndex.getLangAccess().provideLang`), the loot table and the `mineable/pickaxe` tag are generated into `src/generated/resources`.

#### Fixed

- The goggles showed "Gas venting" even when the basin had no power and was not reacting; the line now requires actual current (`|I| > 0.01 A`) and an unblocked output.

#### Changed

- Blockstate and item model generation for `EBBlocks` is disabled in Registrate (it looked up textures by block id and would overwrite the custom model); they stay as hand-written JSON.
- The loot table and mining tag moved out of `src/main/resources` and are now produced by datagen, avoiding duplicate file entries.

## [0.1.0] — 2026-12-04

首个可玩版本：电解工作盆、真实电学模型、法拉第计量与气体输出。

First playable release: the electrolysis basin, a real electrical model, Faraday accounting and gas output.

### 中文

#### 新增

- **电解工作盆方块**：盆形单方块，自带模型与 32×32 贴图，支持水平朝向、扳手旋转、掉落物入盆、管道注液与漏斗投料。
- **电学模型**：自定义非线性元件接入交错电网的 MNA 求解器。槽电压低于分解电压 `E0` 时几乎不导电；高于 `E0` 时按 `I = (U − E0) / R` 通流。曲线奇对称，正接反接都能电解。
- **法拉第计量**：每 tick 累计 `Q += |I| × 0.05 C`，攒够配方要求的电荷量才产出一批，产量由电流决定而非固定时长。
- **热学**：额定约 80 W，180 °C 过热爆炸。
- **储液**：输入 2×1000 mB、输出 2×1000 mB，支持桶装与管道交互。
- **气体**：接入机巧新生的气体系统，输入 3×1000 L、输出 3×1000 L，压力上限 1 atm；六面均可抽气。盆口敞开时产出的气体直接逸散、罐内存量也会持续排空；封口（满碰撞箱方块或 `electrolysisbasin:gas_seals` 标签）后才会储存。
- **设备接线器支持**：四个水平面可贴交错电网的设备接线器，接线器自带正负端子，无需专用接线柱。
- **工程师护目镜**：显示当前配方的电压与电阻、逸散 / 堵塞状态、内容物（物品 / 流体 / 气体），按 Create 的统一排版与配色。
- **JEI 分类**：动态电解工作盆与气泡效果，展示输入输出槽位与配方参数。
- **配方类型**：`electrolysisbasin:electrolysis`，支持物品 / 流体 / 气体原料与产物，附带 `voltage`、`resistance`、`charge` 三个电学字段与合法性校验。
- **配方**：水电解——250 mB 水 → 500 GU 氢气 + 250 GU 氧气（E0 6.0 V / R 3.0 Ω / 48.25 C）。
- 中英文语言文件、方块状态、物品模型与掉落物。

#### 已知限制

- 目前只有一条电解配方。
- 气罐容量刻意设得很小（每罐 1000 GU）；封口且不接管路时几批就会堵塞，这是设计意图，不是缺陷。
- 1 atm 的压力上限意味着靠压差向管道推气的能力有限，可能需要泵或消费者。
- 方块状态、模型与配方目前是手写 JSON，尚未接入数据生成。

### English

#### Added

- **Electrolysis basin block**: a single-block basin with its own model and 32×32 texture; horizontal facing, wrench rotation, dropped-item insertion, pipe filling and funnel input.
- **Electrical model**: a custom nonlinear element stamped into Create: Power Grid's MNA solver. Below the decomposition voltage `E0` the cell draws almost no current; above it, `I = (U − E0) / R`. The curve is odd-symmetric, so reversed polarity still electrolyses.
- **Faraday accounting**: `Q += |I| × 0.05 C` per tick; a batch is produced once the recipe's charge requirement is met, so throughput follows current rather than a fixed duration.
- **Thermal model**: roughly 80 W rated, exploding above 180 °C.
- **Fluid storage**: 2×1000 mB input and 2×1000 mB output, with bucket and pipe interaction.
- **Gases**: integrated with Create Crafted Beginning's gas system; 3×1000 L in, 3×1000 L out, capped at 1 atm, extractable from all six sides. With the basin open, produced gas vents and stored gas is drained continuously; sealing it (a full-collision block or any block in the `electrolysisbasin:gas_seals` tag) enables storage.
- **Device connector support**: Power Grid device connectors attach to the four horizontal faces, providing their own positive/negative terminals — no dedicated terminals on the block.
- **Engineer's goggles**: shows the active recipe's voltage and resistance, venting/blocked state and contents (items, fluids, gases), following Create's layout and colour conventions.
- **JEI category**: animated basin with bubbling effects, input/output slots and recipe parameters.
- **Recipe type**: `electrolysisbasin:electrolysis`, supporting item/fluid/gas ingredients and results plus `voltage`, `resistance` and `charge` fields with validation.
- **Recipe**: water electrolysis — 250 mB water → 500 GU hydrogen + 250 GU oxygen (E0 6.0 V / R 3.0 Ω / 48.25 C).
- Chinese and English localisation, blockstate, item model and loot table.

#### Known limitations

- Only one electrolysis recipe so far.
- Gas tanks are intentionally small (1000 GU each); a sealed basin without piping jams after a few batches by design.
- The 1 atm pressure ceiling limits how much gas can be pushed into pipes by pressure alone; a pump or consumer may be required.
- Blockstates, models and recipes are hand-written JSON; data generation is not wired up yet.
