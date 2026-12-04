# Create: Electrolysis Basin — 商店页文案

## 中文

### Summary

为机械动力添加一台由交错电网供电的电解工作盆：槽电压超过电解液的分解电压才会产生电流，产量按累计电荷量计算，氢气、氧气等产物通过机巧新生的气体系统输出。

### Description

**电解工作盆（Electrolysis Basin）** 是机械动力的附属方块，把交错电网（Create: Power Grid）的直流电接进一只盆里，用真实的电压、电流与电荷关系驱动电解反应。

#### 电学模型

电解槽在电路里不是固定电阻，而是一条带分解电压的非线性折线：

- 槽电压低于分解电压 E0 时几乎不导电，没有电流、没有产物；
- 超过 E0 后按 `I = (U − E0) / R` 通流，R 为该配方的槽电阻；
- 曲线是奇对称的——正接反接都能电解，只是阴阳极互换。

这条折线作为自定义元件接入交错电网的 MNA 求解器，因此电源内阻、线路压降、变压器抽头都会真实影响工作点。电解槽是低压大电流设备，把 26 V 的太阳能板直接接上去只会让它过热炸掉；正确做法是先降压。

#### 法拉第计量

产量不按时间计算，而按电荷计算：每 tick 累计 `Q += |I| × 0.05 C`，攒够配方要求的电荷量才产出一批。电压越高电流越大、批次越快，但 `I²R` 的损耗同时变成热。方块额定约 80 W，超过 180 °C 会爆炸。

#### 气体

产物走机巧新生（Create Crafted Beginning）的气体系统，可以接气密管道、气罐与气体注入室：

- 输出 3×1000 L 气罐，压力上限 1 atm（每罐 1000 GU）；
- 盆口敞着时气体直接逸散到空气（带 CCB 的释放反馈），罐里的存量也会持续排空；
- 盖上任意满碰撞箱方块，或放置 `electrolysisbasin:gas_seals` 标签里的方块（气密泵、气密管道等）即可封口收集。

#### 交互

- 用交错电网的**设备接线器**在四个水平面接电，无需专用接线柱；
- 管道注液、漏斗投料、六面物品/流体/气体能力；
- 工程师护目镜显示当前配方的电压与电阻、逸散/堵塞状态、内容物；
- JEI 提供带动态方块与气泡效果的电解分类。

#### 当前内容

- 电解工作盆方块（借用机械动力盆体比例的自有模型）；
- 水电解配方：250 mB 水 → 500 GU 氢气 + 250 GU 氧气（E0 6.0 V / R 3.0 Ω / 48.25 C）；
- 完整的电学、热学、气体与 JEI 支持。

#### 依赖

| 模组 | 版本 |
| --- | --- |
| Minecraft / NeoForge | 1.21.1 / 21.1.251+ |
| Create | 6.0.10 |
| Create: Power Grid（交错电网） | 0.6.2 |
| Create Crafted Beginning（机巧新生） | 0.1.2 |

JEI 为可选依赖，仅提供配方查看。

#### 计划

更多电解配方（盐水、金属沉积、熔盐电解）、流体液面渲染、粒子与音效强化、数据生成。

---

## English

### Summary

An electrolysis basin for Create, powered by Create: Power Grid. Current only flows once the cell voltage exceeds the electrolyte's decomposition voltage, production scales with accumulated charge, and gases are handled by Create Crafted Beginning's gas system.

### Description

**Electrolysis Basin** is a Create addon block that routes direct current from Create: Power Grid into a basin and drives electrolysis with real voltage, current and charge relationships.

#### Electrical model

The cell is not a fixed resistor but a nonlinear, piecewise-linear element with a decomposition voltage:

- below E0 the cell draws almost no current — no current, no products;
- above E0 it conducts as `I = (U − E0) / R`, where R is the recipe's cell resistance;
- the curve is odd-symmetric, so reversed polarity still electrolyses, only swapping anode and cathode.

The element is stamped directly into Power Grid's MNA solver, so source impedance, wire drop and transformer taps all affect the operating point. The cell is a low-voltage, high-current device: feeding it from a 26 V solar panel will overheat and destroy it — step the voltage down first.

#### Faraday accounting

Production is driven by charge, not by time: the basin accumulates `Q += |I| × 0.05 C` each tick and emits a batch once the recipe's charge requirement is met. Higher voltage means more current and faster batches, but `I²R` losses become heat. The block is rated around 80 W and explodes above 180 °C.

#### Gases

Products use Create Crafted Beginning's gas system and connect to airtight pipes, tanks and the gas injection chamber:

- 3×1000 L output tanks, capped at 1 atm (1000 GU per tank);
- with the basin open to the sky, produced gas vents to the atmosphere (with CCB's release feedback) and stored gas is drained as well;
- cover the opening with any full-collision block, or place a block from the `electrolysisbasin:gas_seals` tag (airtight pumps, pipes, …) to seal it and collect gas.

#### Interaction

- Power it with Power Grid **device connectors** on any of the four horizontal faces — no dedicated terminals;
- fluid pipes, funnels and item/fluid/gas capabilities on all six sides;
- Engineer's goggles show the active recipe's voltage and resistance, venting/blocked state and contents;
- a JEI category with an animated basin and bubbling effects.

#### Current content

- the electrolysis basin block (own model, basin proportions);
- water electrolysis: 250 mB water → 500 GU hydrogen + 250 GU oxygen (E0 6.0 V / R 3.0 Ω / 48.25 C);
- full electrical, thermal, gas and JEI support.

#### Requirements

| Mod | Version |
| --- | --- |
| Minecraft / NeoForge | 1.21.1 / 21.1.251+ |
| Create | 6.0.10 |
| Create: Power Grid | 0.6.2 |
| Create Crafted Beginning | 0.1.2 |

JEI is optional and only provides recipe viewing.

#### Roadmap

More recipes (brine, metal deposition, molten salt electrolysis), fluid surface rendering, additional particles and sounds, data generation.
