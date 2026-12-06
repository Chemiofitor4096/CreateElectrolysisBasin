# Changelog

所有值得记录的改动都会写在这里。格式参考 [Keep a Changelog](https://keepachangelog.com/)，版本号遵循语义化版本。
All notable changes are documented here. Format follows Keep a Changelog; versions use semantic versioning.

## [Unreleased]

### 中文

- **两种机器**：标准电解工作盆（自带两个接线柱，250 °C 过热）与耐热电解工作盆（无接线柱，800 °C 过热，储罐加倍），共用同一套方块实体逻辑。
- **连续产出**：产量不再攒满一批才出，而是每 tick 按 `|I| × dt` 推进批次进度、按比例补足整数产物与消耗；可用配置回退到整批产出。
- **温度参与**：配方新增 `min_temperature`，低于它只通流加热、不产出；大电流的 `I²R` 自热是主要升温手段，盆下方的烈焰人燃烧室可按配置注入额外功率；护目镜会提示「温度不足」。
- **配置**：新增 `config/electrolysisbasin-server.toml`，按机器分节配置过热点、热质量、散热系数、产量倍率和外热功率。
- **KubeJS**：配方支持 `.minTemperature(...)`。
- JEI 在配方底部显示温度需求。

### English

- **Two machines**: the standard Electrolysis Basin (built-in terminals, 250 °C overheat) and the Refractory Electrolysis Basin (no terminals, 800 °C overheat, larger tanks), sharing one block entity implementation.
- **Continuous production**: instead of producing whole batches, progress advances every tick by `|I| × dt` and integer outputs/inputs are topped up proportionally; a config option restores batch mode.
- **Temperature**: recipes gained `min_temperature`; below it the basin only conducts and heats without producing. `I²R` self-heating is the main heat source, and a blaze burner underneath can inject extra power; goggles report "Too cold".
- **Config**: new `config/electrolysisbasin-server.toml` with per-machine overheat temperature, thermal mass, dissipation factor, output scale and external heat values.
- **KubeJS**: recipes accept `.minTemperature(...)`.
- JEI shows the temperature requirement under the recipe.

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
