# Create: Electrolysis Basin — 商店页文案

## 中文

### Summary

为机械动力添加由交错电网供电的电解工作盆：电压决定电流、电流决定产量。标准盆做常温工艺，耐热盆做熔盐级别的高温工艺，配方还可以要求最低温度。

### Description

**电解工作盆** 是机械动力的附属方块，把交错电网（Create: Power Grid）的直流电接进盆里，用真实的电压、电流与电荷关系驱动电解反应。它包含两台机器：标准盆用于常温工艺，耐热盆用于高温工艺。

#### 电学模型

电解槽在电路里不是固定电阻，而是一条带分解电压的非线性折线：

- 槽电压低于分解电压 E0 时几乎不导电，没有电流、没有产物；
- 超过 E0 后按 `I = (U − E0) / R` 通流，R 为该配方的槽电阻；
- 曲线奇对称——正接反接都能电解，只是阴阳极互换。

#### 连续产出

产量跟着电荷走，而不是跟着时间走：每 tick 进度推进 `|I| × dt / charge`，产物与消耗按比例补成整数，因此电流越大出得越快，而不是一顿一顿地整批产出。一 tick 可以跨过多批。

#### 温度

配方可以要求最低温度。温度不够时机器仍然通流、继续升温，但不产出；护目镜显示「温度不足」，JEI 在配方底部标出需求。

- `I²R` 自热是主要升温手段——加大电流才能上高温；
- 盆下方的烈焰人燃烧室可额外注入功率（可配置）；
- 每台机器有自己的过热点，持续超过就会爆炸：标准盆 250 °C，耐热盆 800 °C；耐热盆的热质量更大，升温更慢。

#### 气体

产物走机巧新生（Create Crafted Beginning）的气体系统：

- 两台机器都是 3×1000 L 气罐（2×1000 mB 储液），压力上限 1 atm；
- 盆口敞着时气体直接逸散到空气，罐里的存量也会持续排空；
- 盖上任意满碰撞箱方块，或放置 `electrolysisbasin:gas_seals` 标签里的方块（气密泵、气密管道等）即可封口收集。

#### 交互

- 标准盆自带两个接线柱（位于相对的两个面），可以直接接线，也可以在任意水平面贴设备接线器；
- 耐热盆没有接线柱，只能通过设备接线器接电；
- 六面的物品 / 流体 / 气体能力，管道注液、漏斗投料；
- 工程师护目镜显示配方电压与电阻，以及状态行（没有电解液 / 气体逸散中 / 输出已满 / 温度不足）和内容物；
- JEI 分类带动态盆与气泡效果，两台机器都登记为催化剂，高温配方自动切换成耐热盆模型；
- Ponder 提供标准盆的入门场景。

#### 配方与脚本

- 本模组不自带气体和示例配方：具体工艺由配套内容模组或数据包提供，示例见 `docs/kubejs-example.js`；
- 配方是内容入口：物品、流体、气体原料与产物，外加 `voltage`、`resistance`、`charge`、`min_temperature`；
- KubeJS：`event.recipes.electrolysisbasin.electrolysis(...)`，支持 `.minTemperature(...)`，气体用机巧新生的 `CCBGas.of(...)`。

#### 配置

`config/electrolysisbasin-server.toml` 按机器分节提供过热点、热质量、散热系数与产量倍率，另有外热功率和"退回整批产出"的开关。

---

## English

### Summary

An electrolysis basin for Create, powered by Create: Power Grid — voltage drives current, current drives output. A standard basin for ambient processes and a refractory one for molten-salt temperatures, with optional minimum-temperature recipes.

### Description

**Electrolysis Basin** is a Create addon that routes direct current from [Power Grid](https://www.curseforge.com/minecraft/mc-mods/power-grid) into a basin and drives electrolysis with real voltage, current and charge relationships. It ships as two machines: a standard basin for ambient processes and a refractory basin for high-temperature work.

#### Electrical model

- below E0 the cell draws almost no current — no current, no products;
- above E0 it conducts as `I = (U − E0) / R`, where R is the recipe's cell resistance;
- the curve is odd-symmetric, so reversed polarity still electrolyses, only swapping anode and cathode.

#### Continuous production

Production follows charge, not wall time: every tick the basin advances `progress` by `|I| × dt / charge` and tops up integer outputs and inputs proportionally, so throughput scales smoothly with current instead of arriving in chunky batches. A single tick may span several batches.

#### Temperature

Recipes can require a minimum temperature. Below it the basin still conducts and heats up, but does not produce; goggles report "Too cold" and JEI marks the requirement under the recipe.

- `I²R` self-heating is the main heat source — push more current to reach higher temperatures;
- a blaze burner placed underneath injects extra power (configurable);
- each machine has its own overheat temperature and explodes when it stays above it: 250 °C for the standard basin, 800 °C for the refractory one, which has more thermal mass and heats up more slowly.

#### Gases

Products use [Create Crafted Beginning](https://www.curseforge.com/minecraft/mc-mods/create-crafted-beginning)'s gas system.

- both machines use 3×1000 L gas tanks (and 2×1000 mB of fluid), capped at 1 atm;
- with the basin open to the sky, produced gas vents to the atmosphere (with CCB's release feedback) and stored gas drains as well;
- cover the opening with any full-collision block, or place a block from the `electrolysisbasin:gas_seals` tag (airtight pumps, pipes, …) to seal it and collect gas.

#### Interaction

- the standard basin has two built-in terminals on opposite faces — run wires straight to them, or attach Power Grid **device connectors** to any horizontal face;
- the refractory basin has no terminals and is powered through device connectors;
- fluid pipes, funnels and item/fluid/gas capabilities on all six sides;
- Engineer's goggles show the active recipe's voltage and resistance plus status lines (no electrolyte / venting / output full / too cold) and the contents;
- a JEI category with an animated basin and bubbling effects, listing both machines as catalysts and switching to the refractory model for hot recipes;
- a Ponder scene covering the standard setup.

#### Recipes and scripting

- the mod ships no gases or example recipes: content is provided by the companion mod or a datapack, see `docs/kubejs-example.js`;
- recipes are the content entry point: item, fluid and gas ingredients and results plus `voltage`, `resistance`, `charge` and `min_temperature`;
- KubeJS: `event.recipes.electrolysisbasin.electrolysis(...)` with `.minTemperature(...)`, using Create Crafted Beginning's `CCBGas.of(...)` for gases.

#### Configuration

`config/electrolysisbasin-server.toml` exposes per-machine overheat temperature, thermal mass, dissipation factor and production multiplier, plus the external heat values and a switch that restores whole-batch production.
