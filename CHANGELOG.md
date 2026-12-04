# Changelog

所有值得记录的改动都会写在这里。格式参考 [Keep a Changelog](https://keepachangelog.com/)，版本号遵循语义化版本。
All notable changes are documented here. Format follows Keep a Changelog; versions use semantic versioning.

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

## [Unreleased]

- 更多配方：盐水电解、金属沉积、熔盐电解。
- 盆内物品与输出动画渲染。
- 更丰富的粒子与音效。
- 数据生成（方块状态、模型、配方、标签）。
