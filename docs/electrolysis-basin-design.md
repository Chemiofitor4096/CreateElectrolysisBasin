# 电解工作盆 · 设计文档

> 状态（0.3.0）：本模组已移除自己注册的气体，机器保留气体能力与 `gas_seals` 标签，具体工艺配方由配套内容模组提供。本文中关于氢/氧/氯的段落是设计过程记录。


> 目标方块：`electrolysisbasin:electrolysis_basin`（电解工作盆）
> 环境：Minecraft 1.21.1 / NeoForge 21.1.251 / Create 6.0.10-280 / Create: Power Grid 0.6.2 / Create Crafted Beginning 0.1.2（气体）
> 状态：设计稿 + 三个已编译通过的骨架类（见 4.3）。所有 API 结论都来自本机 jar 反编译 + 对应源码分支核对，见文末「依据」。

---

## 0. 一句话设计与关键数字

一个**自带正负接线柱的盆**：倒进电解液，接上直流电，电压超过该电解液的**分解电压**后才有电流；电流按法拉第定律一点点"电"出产物。电压决定电流，电流决定速度，功率决定它会不会烧起来。

| 项目 | 取值 | 说明 |
| --- | --- | --- |
| 额定功率 | 80 W | 超过持续升温 |
| 过热点 | 180 °C | 到点爆炸（可配置关闭） |
| 热质量 / 散热 | 3.0 J/K · 0.6 W/K | 与 Power Grid 同类机器同量级 |
| 典型工作点 | 8–16 V，1–4 A | 高压电源必须降压再用 |
| 储液 | 输 2×1000 mB / 出 2×1000 mB | 与 Create 的 Basin 一致 |
| 储气 | 输 3×1000 L / 出 3×1000 L，压力上限 1 atm → 每罐 1000 GU | 机巧新生的气体单位 |
| 物品 | 输 9 格 / 出 9 格 | 同上 |

---

## 1. 调研一：Create 的 Basin 到底是什么

结论先说：**Basin 是个纯容器，自己不干活**。加工是"盆上方放一台机器"（机械搅拌器 / 压机 / 注液器 / 分液器），机器去驱动盆里的配方。

### 1.1 结构

`BasinBlockEntity extends SmartBlockEntity`（`BasinBlockEntity.java:78`）：

- 输入 9 格 + 输出 9 格（`BasinInventory(9)`，输出 `forbidInsertion()`，`BasinBlockEntity.java:111-114`）
- 输入 2×1000 mB + 输出 2×1000 mB（`SmartFluidTankBehaviour`，`BasinBlockEntity.java:154-158`）
- 对外能力是 `CombinedInvWrapper` / `CombinedTankWrapper`（`BasinBlockEntity.java:116, 162`），方块本身实现 `IBE<BasinBlockEntity>`（`BasinBlock.java:53`）
- 物品掉落进盆、管道/漏斗/注液器交互，全靠 `BasinBlock` 的 `useItemOn` / `updateEntityAfterFallOn`（`BasinBlock.java:88-151`）

### 1.2 谁让它动起来

`BasinOperatingBlockEntity extends KineticBlockEntity`（`BasinOperatingBlockEntity.java:31`）是"上方操作器"的公共基类：

- 每 tick 拿到脚下的盆 `getBasin()`（`worldPosition.below(2)`，`BasinOperatingBlockEntity.java:172-179`）
- `getMatchingRecipes()` 用 `RecipeTrie` 找配方（`:133-168`），命中就 `startProcessingBasin()`，跑完调 `applyBasinRecipe()`（`:110-131`），后者直接调用 `BasinRecipe.apply(basin, currentRecipe)`
- 它要求**转速**：`updateBasin()` 在 `getSpeed() == 0` 时直接返回（`:69-75`）

`BasinRecipe.apply(...)` 是静态工具（`BasinRecipe.java:61-177`）：模拟一遍 → 扣物品/抽流体 → 校验热量 → 校验产物放得下（`basin.acceptOutputs(...)`）→ 真扣。热量来自**盆下面**的方块，`BasinBlockEntity.getHeatLevelOf(BlockState)` 是 **public static**（`BasinBlockEntity.java:618-624`），可以直接复用。

### 1.3 对我们的三条直接结论

1. **"盆"这个概念在 Create 里就是容器 + 能力 + 交互**，不值得也没必要继承 `BasinBlockEntity`（它的 BE 类型写死在 `AllBlockEntityTypes.BASIN`）。我们照抄它的容器语义（9+9 格、2+2 罐、掉落物入盆、扳手调朝向），但 BE 从 Power Grid 的 `ElectricBlockEntity` 继承。
2. **不采用"上方操作器"方案**（做一个电极头去驱动原版盆）。那样代码少，但方块就不叫"工作盆"了，而且电极头要占上方空间、要和搅拌器抢位置。**独立方块**更符合命名与设计意图。
3. **热量接口免费**：想支持"熔融盐电解"时，直接 `BasinBlockEntity.getHeatLevelOf(level.getBlockState(pos.below()))` 读出下方是烈焰人燃烧室还是 Power Grid 的电热盆底。

---

## 2. 调研二：交错电网的电学模型（这是设计的地基）

### 2.1 单位与时间基准

Power Grid 用**纯 SI 单位**：伏特、安培、欧姆、瓦特、摄氏度。一次求解 tick = **0.05 秒**（`ElectricalNetwork.getDeltaTime() = 0.05 / multiTicks`；`ThermalBehaviour.applyTickPower` 里也是 `power / 20f` 折算成每 tick 焦耳）。

这一点决定了我们的计量方式：**电荷累积必须是 `Q += I × 0.05`**，而不是"每 tick 加一个整数进度"。

### 2.2 方块侧的三件套

| 角色 | 类 | 关键点 |
| --- | --- | --- |
| 方块 | `ElectricBlock`（抽象，实现 `IElectric`） | 用 `setTerminalCollection(...)` 声明接线柱；`IBE<BE>` 接 BE |
| 方块实体 | `ElectricBlockEntity extends SmartBlockEntity implements IElectricEntity` | 它**本身就是 Create 的 SmartBlockEntity**，所以能同时挂 Create 的储罐/库存 behaviour |
| 电学行为 | `ElectricBehaviour`（自动创建） | 持有节点与元件，负责入网、同步 |

必须实现的一个方法（`IElectricEntity.java:33`）：

```java
void buildCircuit(CircuitBuilder builder);
```

而且它是在 `super.addBehaviours(...)` **内部**被调用的（`ElectricBehaviour` 构造时，`ElectricBehaviour.java:74-81`）。也就是说：你在 `addBehaviours` 里 `super` 之后，`buildCircuit` 里赋值的元件字段已经可用了——`ResistorBlockEntity` 正是靠这一点在 `addBehaviours` 里改电阻。

接线柱的声明方式是"给每个 blockstate 一组 `TerminalBoundingBox`"，电阻方块是最小范例（`AbstractResistorBlock.java:28-40`）：

```java
private static final TerminalBoundingBox[] TERMINALS = new TerminalBoundingBox[] {
    new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 7, 4, 0.5, 9, 6, 3),
    new TerminalBoundingBox(IDecoratedTerminal.CONNECTOR, 7, 4, 13, 9, 6, 15.5)
};
// 构造里：
setTerminalCollection(surfaceTerminals(this, TERMINALS, SHAPE1, SHAPE2));
```

`IDecoratedTerminal` 自带正负极标签和颜色，正好给"正负接线柱"用（`IDecoratedTerminal.java`）：

```java
Component POSITIVE = ... // "generic.positive_terminal", RED
Component NEGATIVE = ... // "generic.negative_terminal", BLUE
int RED = 0xFF3B3B, BLUE = 0x3B80FF;
```

另外 `TerminalBoundingBox` 同时实现 `ITerminalPlacement` 和 `IDecoratedTerminal`，所以**不用写任何渲染代码**，电线会自动吸附到 `getOrigin()`，描边也会自动并进方块外形。

### 2.3 电路元件：怎么做一个"非线性电阻"

这是本设计最关键的 API。`AbstractElectricWire` 提供：

```java
public double potentialDifference();  // V(node1) - V(node2)，带符号
public double current();              // 默认 = potentialDifference() * conductance()
public double power();                // 微 tick 平均功率
public abstract double conductance();
public void stamp(IAdmittanceAdder admittance, double change);  // 只盖导纳
```

非线性元件要在每个牛顿迭代里**重新线性化**，做法可以照抄 Power Grid 自己的 PN 结（`PNJunctionWire.java`，实现 `ISolverHook`）：

```java
public void startIteration(int iteration) {
    // 1. 用上一次解算出的电压算出新的工作点
    // 2. network.updateConductance(this, G_new - G_old)
    // 3. Ieq = I - G_new * V   （等效电流源）
}
public void addResidual(IResidualAdder residual) {
    residual.add(node1.getIndex(),  Ieq);
    residual.add(node2.getIndex(), -Ieq);
}
```

也就是说：**电流 = 电导 × 电压 + 常量电流源**，用 `G` 和 `Ieq` 两个数描述任意一条 I–V 曲线。我们的电解槽正好可以用两段直线精确描述，甚至不需要牛顿法那么复杂。

### 2.4 热学与"硬核"的部分

`ThermalBehaviour` 一行不给也照样能跑，但给了就有完整的过热逻辑：

```java
ThermalBehaviour.always(this, 热质量, 散热系数, 爆炸温度);
// 每 tick: ΔT = (P_in - 散热系数×(T - 环境温度)) / 20 / 热质量
// T 持续 ≥ 爆炸温度 且还在上升 → 3 tick 后爆炸（overheatCallback / explode）
```

`applyPower(wire)` 是官方入口：它会把 `wire.power()` 喂给热学行为，同时给 `tickAudio()` 提供音量。**每个 `electricalTick()` 都要调它**，否则不升温也没有电流声。

### 2.5 一个必须知道的坑：`resistance()` 对附属模组不友好

`IElectricEntity.resistance()` 会走 `ResistanceValues.get(block)`，找不到就 **抛异常**（`ResistanceValues.java:28-44`）；而 Power Grid 自己的注册器 `CResistance.setResistance(...)` 对非本模组方块直接 `throw new IllegalStateException`。`ThermalValues.getPower/getMass` 同理。

**对策**：我们的方块不复用这套查询，电阻/分解电压全部来自**配方**，热学参数用 `ThermalBehaviour.always(this, 3f, 0.6f, 180f)` 硬编码（或者实现 `ResistanceValues.Provider` 再用公开的 `ResistanceValues.register(...)`，二选一）。

### 2.6 数值量级参考（用来校准我们的配方）

| 设备 | 电阻 | 额定功率 | 折算工作电压 |
| --- | --- | --- | --- |
| 加热线圈 `heating_coil` | 25 Ω | 60 W | ≈ 38.7 V |
| 电热盆底 `basin_heater` | 10 Ω | ≈ 2608 W（等效 SU 换算） | ≈ 161 V |
| 电机 `electric_motor` | 25.6 Ω | — | — |
| 太阳能板 | — | — | Voc 26.4 V / Isc 3.3 A |
| 铜线 | 0.0015 Ω/段 | 最大 80 A | — |
| 电压表量程 | — | — | 2 / 20 / 200 / 2000 V |
| 电流表量程 | — | — | 0.02 / 0.2 / 2 / 20 A |

Power Grid 里**没有** LV/MV/HV 的电压常量，只有方块名字；别把现实电网的等级套进来。上表说明"几十伏、几安、几十瓦"是这个模组的常规区间。

---

## 3. 设计

### 3.1 形态与交互

```
        ┌──────────────┐
        │              │         ← 盆身就是普通盆，不做接线柱模型
        │   ~~~~~~~    │
        │  电解液液面   │
        └──────────────┘
         [接线器]           ← "设备接线器"贴四个水平面之一，
                            它自带红/蓝正负端子，桥接到盆里的两个节点
```

- 外形/碰撞箱：尺寸沿用 Basin（16×16 底、14 高），碰撞箱仍用 `AllShapes.BASIN_*`；**模型和贴图是本模组自己的**（Blockbench 导出的 `block.json` + 32×32 的 `electrolytic_basin.png`，贴图有 144 个全透明像素，所以模型里必须写 `"render_type": "minecraft:cutout"`，否则透明面会变成黑块）。方块状态四个朝向都指向 `electrolysisbasin:block/electrolysis_basin`。
- 液面渲染由 `ElectrolysisBasinRenderer` 负责，照抄 Create 的 `BasinRenderer`：输入/输出罐总量 → 归一化液面高度（带平方缓动）→ 按每种液体占比横向切分 `renderFluidBox`。
- **不做接线柱，走设备接线器**。Power Grid 的机器本来就靠"设备接线器"（`DeviceConnectorBlock`）接电，接线器自己带那一对红/蓝端子，并且它的电学行为是 `ProxyElectricBehaviour`——**直接把接线器的端子 0/1 转发到相邻方块的两个节点上**：

```java
// ProxyElectricBehaviour，节选
@Override public @Nullable OwnedFloatingNode getTerminal(int index) {
    return getMainBehaviour().map(b -> b.getTerminal(index)).orElseGet(() -> super.getTerminal(index));
}
```

所以我们要做的只有两件事：

```java
// 方块：允许贴接线器，且只贴水平四面（顶面留给投物品，底面朝地）
public class ElectrolysisBasinBlock extends HorizontalElectricBlock implements IBE<...>, IAcceptConnector {
    @Override public boolean canConnect(LevelReader world, BlockPos pos, BlockState state, Direction side) {
        return side.getAxis().isHorizontal();
    }
    // isPolarized() 返回 true → 接线器会显示"+"（红）/"−"（蓝）两个端子
}
```

```java
// 方块实体：电路里声明两个节点，元件接在它们之间
@Override public void buildCircuit(CircuitBuilder builder) {
    builder.setTerminalCount(2);
    cell = new ElectrolysisWire(builder.terminalNode(0), builder.terminalNode(1));
    builder.add(cell);
}
```

于是方块本身**零终端几何**（没有 `TerminalBoundingBox`、不占模型、不占贴图），接线器贴在盆壁上就能通电；`canSurvive` 里 Power Grid 要求邻居的碰撞箱在那一面"遮住"接线器的检测盒，盆壁的碰撞箱正好满足。

- **不按"左右各放一个"做判定**：两个接线器在电学上是同一对节点的两个并联接入点（`getTerminal` 直接转发主 behaviour 的节点），第二个不会带来任何新的物理，只会制造"少装一个就不工作"的隐形失败。详见 §3.10。
- 交互完全照抄 Basin：空手右键倒出、手持桶/容器右键灌注、上方投物品进盆、扳手调朝向、漏斗/溜槽/注液器都能对接。
- 护目镜信息：**只显示当前配方（E0 / R）、输出堵塞状态和容器内容**。电压、电流、功率、温度、累计电荷一律不放进 tooltip——交错电网有电压表、电流表、温度计，这些量应该由玩家用仪表去测，这是这个模组的硬核前提。排版约定统一如下（和 Create 的 Basin 一致）：

  | 类型 | 缩进 | 格式 | 例子 |
  | --- | --- | --- | --- |
  | 标题 / 分组标题 | 0 | `名称：`，冒号结尾，无值 | `内容物：` |
  | 分组内容 / 条目 | 1 | `名称 值 单位`，空格分隔、无冒号、单行不换行 | `电压 6.00 V`、`水 1,000 mB` |
  | 状态提示 | 1 | 单独一行，不带值 | `气体逸散中` |

  物品名灰色 + `xN` 绿色，流体名灰色 + 数量蓝色，气体名灰色 + 数量青色——和 Create 的配色一致。分组为空时整组（含标题）不显示。

  实际效果：

  ```
  电解工作盆
      气体逸散中
  电解槽：
      电压 6.00 V
      电阻 3.00 Ω
  内容物：
      水 1,000 mB
      氧气 500 GU
  ```


### 3.2 电学模型：带分解电压的非线性电阻

一个电解池的直流特性就是一条**奇对称**折线：

```
I(U) = 0                          (|U| ≤ E0)    ← 分解电压，没到就不反应
I(U) = (U - sign(U)·E0) / R       (|U| > E0)    ← 过了阈值就是欧姆行为
```

- `E0`：**分解电压**（V），由配方给；
- `R`：**槽电阻**（Ω），由配方给（电解质导电率、极板面积、极距的抽象）；
- **正接反接都能电解**：电解池本身没有"二极管"性质，反接只是阴阳极互换，电流大小一样（`|I| = (|U| − E0)/R`）。单槽只有一个产出方向，产物与极性无关，所以"电压到位就干活"，玩家插反了不会一头雾水；
- 只有明确的单电极过程（例如铜阳极溶解、牺牲阳极）才需要真正的单向性，那是以后做"电极材质"时的事，见 §5。

对应到求解器，就是 `G` 和 `Ieq`：

| 区间 | 电导 G | 等效电流源 Ieq = I − G·U |
| --- | --- | --- |
| 停用 / 无电解液 | `G_MIN`（1e-8） | 0 |
| \|U\| ≤ E0 | `G_MIN`（1e-8） | 0 |
| \|U\| > E0 | `1/R` | `−sign(U)·E0/R` |

代码骨架（约 60 行，可直接落地，实际文件见 `ElectrolysisWire.java`）：

```java
@Override
public void startIteration(int iteration) {
    double v = potentialDifference();
    double newG, i;
    if (active && Math.abs(v) > decompositionVoltage) {
        newG = 1.0 / resistance;
        i = (v - Math.copySign(decompositionVoltage, v)) / resistance;  // 反接时 E0 跟着换向
    } else {
        newG = ElectricalNetwork.G_MIN;
        i = 0;
    }
    network.updateConductance(this, newG - G);
    G = newG;
    Ieq = i - G * v;
}

@Override public void addResidual(IResidualAdder residual) {
    residual.add(node1.getIndex(),  Ieq);
    residual.add(node2.getIndex(), -Ieq);
}

@Override public double conductance() { return G; }
@Override public double current() { return Ieq + G * potentialDifference(); }
```

在 BE 里只要两行：

```java
@Override
public void buildCircuit(CircuitBuilder builder) {
    builder.setTerminalCount(2);
    cell = new ElectrolysisWire(builder.terminalNode(0), builder.terminalNode(1));
    builder.add(cell);
}

@Override
public void electricalTick() {
    applyPower(cell);   // 热学 + 电流声，官方入口
}
```

**为什么值得这么写**：如果偷懒用固定电阻 + "配方检查电压够不够"，那么在电压低于 E0 时电流照样流、照样发热、照样被电表读到——和这个模组的整个物理叙事冲突。这条折线让"电压不够"变成真实的电学现象，而不是一句 if。

### 3.3 从电到化学：法拉第定律落进配方

量产速率只跟**电荷**有关，不跟时间有关：

```
每 tick：Q += I × 0.05  （库仑）
Q ≥ Q_recipe 时：扣原料、出产物、Q -= Q_recipe
```

现实里 `Q = n·F`（n 为电子摩尔数，F = 96485 C/mol）。游戏内按 **1/1000 缩放**（可配置），即 `1 mol 电子 = 96.485 C`，这样"一桶水"（按 1 mol 算）约 193 C，落在几十秒到几分钟的可玩区间。

配方里的 `charge` 直接写库仑数，数据生成时可以用 `.electrons(n)` 换算，避免玩家心算。

### 3.4 配方格式

沿用 Create 的加工配方骨架（`ingredients` 里物品和流体混排），气体走机巧新生的 `gas_ingredients` / `gas_results`，再加三个电学字段：

```json
{
  "type": "electrolysisbasin:electrolysis",

  "ingredients": [
    { "fluid": "minecraft:water", "amount": 250 }
  ],
  "gas_results": [
    { "id": "electrolysisbasin:hydrogen", "amount": 500 },
    { "id": "electrolysisbasin:oxygen",   "amount": 250 }
  ],

  "voltage": 6.0,
  "resistance": 3.0,
  "charge": 48.25,
  "heat_requirement": "none"
}
```

| 字段 | 类型 | 默认 | 含义 |
| --- | --- | --- | --- |
| `voltage` | double | 6.0 | 分解电压 E0（V），低于它没有电流 |
| `resistance` | double | 3.0 | 槽电阻 R（Ω），决定同样过压下电流多大 |
| `charge` | double | 48.25 | 每批次所需电荷（C） |
| `gas_ingredients` | 列表 | 空 | 气体原料（CCB 格式：`{"ingredient": ..., "amount": GU}`） |
| `gas_results` | 列表 | 空 | 气体产物，`{"id": 气体id, "amount": GU}` |
| `heat_requirement` | 枚举 | `none` | 复用 Create 的 `HeatCondition`（`none/heated/superheated`） |
| `processing_time` | int | 不使用 | **刻意不用**：时间是电流算出来的，写死会自相矛盾 |

实现只有两层，因为 CCB 已经替我们把气体那半截写好了：

```java
// 第 1 层：参数 = CCB 的气体参数 + 三个电学字段
public class ElectrolysisRecipeParams extends GasProcessingRecipeParams {
    public static final MapCodec<ElectrolysisRecipeParams> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
        gasRecipeCodec(ElectrolysisRecipeParams::new).forGetter(Function.identity()),  // 基础四字段 + gas_*
        Codec.DOUBLE.optionalFieldOf("voltage", 6.0).forGetter(ElectrolysisRecipeParams::voltage),
        Codec.DOUBLE.optionalFieldOf("resistance", 3.0).forGetter(ElectrolysisRecipeParams::resistance),
        Codec.DOUBLE.optionalFieldOf("charge", 48.25).forGetter(ElectrolysisRecipeParams::charge)
    ).apply(i, (p, v, r, q) -> { p.voltage = v; p.resistance = r; p.charge = q; return p; }));
}

// 第 2 层：配方 = CCB 的气体配方（它已实现 gas 字段的 validate）
public class ElectrolysisRecipe extends GasProcessingRecipe<RecipeInput, ElectrolysisRecipeParams> { ... }
```

`gasRecipeCodec(...)`、`gasRecipeStreamCodec(...)` 都是 CCB 的 `GasProcessingRecipeParams` 里的 protected static，子类直接调；`GasProcessingRecipe.validate()` 会自动校验气体数量上限（我们覆写 `getMaxGasInputCount()=3`、`getMaxGasOutputCount()=3`，和气罐数量对齐）。

有一个**必须注意的类型限制**：`BasinRecipe` 继承的是 `StandardProcessingRecipe<RecipeInput>`，泛型被钉死成 `ProcessingRecipeParams`，所以既写自定义参数又继承 `BasinRecipe` 是不可能的。代价是 `BasinRecipe.apply(...)` 用不了（它内部 `instanceof BasinRecipe` 才处理流体），要自己抄一份"模拟 → 扣料 → 校验产物"的循环（约 90 行，逻辑照 `BasinRecipe.java:65-177`，再加上气体那一支）。

### 3.4.1 气体（机巧新生）

气体不是流体，CCB 自带一套独立注册表（`createcraftedbeginning:gas`），不能当 `FluidStack` 用。要用到的四件套：

| 用途 | API |
| --- | --- |
| 注册新气体 | `new CCBGasDeferredRegister("electrolysisbasin")` + `register("hydrogen", GasBuilder.builder().tint(0xE8F0FF))` |
| 存气 | `SmartGasTankBehaviour(OUTPUT, be, 2, 容量, GasPressureLimits.HARD_PRESSURE_PA, true).forbidInsertion()` |
| 对外能力 | `GasCapabilities.BLOCK`（`GasHandler`），在 `RegisterCapabilitiesEvent` 里注册 |
| 配方/显示 | `GasStack`、`SizedGasIngredient`、`GasStackRenderer`（JEI 直接复用） |

我们注册三种气体：`hydrogen`、`oxygen`、`chlorine`（CCB 只自带空气/蒸汽/药水气那类，没有这几种）。

![气体染色预览](gas-tints.png)

| 气体 | 染色 | 取色理由 | 公共标签 |
| --- | --- | --- | --- |
| 氢气 `hydrogen` | `#E9F6FF` | 常温无色；纯白在 UI 里等于"没有"，给极淡青白，和氧气拉开明度 | `c:hydrogen` |
| 氧气 `oxygen` | `#9ED4FF` | 取液氧的淡蓝，比氢更深一档，远看不会混 | `c:oxygen` |
| 氯气 `chlorine` | `#C9E15C` | 标志性黄绿；`usableInEquipment(false)`（有毒，不参与装备供气） | `c:chlorine` |

上图是用 CCB 自己的 `textures/gas/icon.png` 按这三个 tint 乘出来的实际观感，不是色块示意。

**标签**：用 `CCBTags.commonGasTag(path)` 生成 `c:` 公共命名空间的标签，配方 JSON 放在 `data/c/tags/createcraftedbeginning/gas/*.json`（和 CCB 自己的 `data/createcraftedbeginning/tags/createcraftedbeginning/gas/*.json` 同构）。现在只做"能被识别"这一层，不建碱性/酸性之类的化学分类——开发初期不急着铺体系。

**容量与单位**：CCB 的气体量用 GU（1 KGU = 1000 GU），`gas_ingredients` 的 `amount` 默认就是 1000 GU。气罐的构造参数是**体积**（L，1 atm 下 1 L = 1 GU），压力上限决定最多能存多少。我们取输入 3 罐、输出 3 罐，每罐 1000 L、上限 1 atm（`GasPressure.REFERENCE_PRESSURE_PA`）——即每罐 1000 GU。这是刻意的低容量：电解盆按常压容器处理，气要尽快导走，不该攒在盆里。

**气体方向**：`GasCapabilities.BLOCK` 注册时忽略 side，所以六个面都能抽气；组合顺序是"输出罐 → 输入罐"，抽气优先抽产物。

**敞口逸散 / 封口储气**：盆口敞着（上方既不是满碰撞箱方块、也不在 `electrolysisbasin:gas_seals` 标签里）时，产出的气体**不进罐**，而是按 `GasReleaseCause.OVERFLOW` 走 `GasReleaseService` 直接排到空气里（带 CCB 自己的音效/轮廓反馈），护目镜显示「气体逸散中」。罐里已有的存量也会每 10 tick 排掉一次（`leakOutputGas`）——敞口时盆里存不住任何气体。盖上任意满碰撞箱方块后气体才进输出罐；封口且罐满时元件极化断电、机器停住、护目镜提示「输出已满」。物品格 / 液罐满了仍然照旧堵塞。

**`electrolysisbasin:gas_seals` 标签**：放在盆正上方时算封口的方块。默认放了机巧新生的气密设备（三种气密泵、气密管道/智能管道、阀门、流量计、压力表、舱口、气罐、气密引擎）——它们碰撞箱不满，但气密性上应该把盆口封住。要加别的方块（比如其它模组的气密泵），往 `data/electrolysisbasin/tags/block/gas_seals.json` 里追加即可，不用改代码。

### 3.5 匹配规则

1. 每 10 tick 或内容变化时刷新：取输入罐/输入格的物品流体组合；
2. 用 `RecipeFinder.get(缓存 key, level, 过滤器)` 拿到本类型的候选；
3. 逐条 `match`：物品够、流体够、热量够（`HeatCondition.testBlazeBurner(heatLevel)`）；
4. **电压窗口**：留下的候选里，取 `voltage ≤ 当前槽电压` 且 `voltage` 最大的一条——电压越高，能驱动的反应越"难"，产物越好；同输入多配方时天然形成玩法分层（低电压只能电解水，升压后才能电解熔盐）；
5. 找不到 → `cellActive = false`（断电状态），电荷缓慢泄漏（每秒 ×0.98）。

> 注：这一步是**纯设计选择**。真实的电化学是"分解电压最低的反应优先发生"，如果以后想要更硬核的选择性，把第 4 条改成"取 `voltage` 最小者"即可，其余不变。

### 3.6 方块实体的一 tick

```java
@Override
public void tick() {
    super.tick();                       // 内部已调用 electricalTick() → applyPower(cell)

    if (level.isClientSide) { tickClient(); return; }

    if (--recipeCooldown <= 0) {        // 每 10 tick 刷新配方
        recipeCooldown = 10;
        updateCurrentRecipe();
    }

    ElectrolysisRecipe recipe = currentRecipe;
    if (recipe == null) { dischargeCharge(); cell.setActive(false); return; }

    double amps = Math.abs(cell.current());         // 正接反接都算，取幅值
    accumulatedCharge += amps * 0.05;               // ← 全部速率都来自这里

    if (accumulatedCharge >= recipe.charge()) {
        if (tryApplyRecipe(recipe)) {
            accumulatedCharge -= recipe.charge();
            notifyChangeOfContents();
        } else {
            cell.setActive(false);                  // 产物放不下 → 极化，电流塌到 0
        }
    }
}
```

注意 `electricalTick()` **只在服务端和虚拟 BE 上跑**（`ElectricBlockEntity.tick()` 的判断），客户端不参与计算，只读同步下来的数值。

### 3.7 失败模式（越硬核越好玩）

| 现象 | 电学表现 | 玩家感受 |
| --- | --- | --- |
| 没电解液 | 元件断电，`I ≈ 0`（G_MIN） | 电表有电压、没电流 |
| 电压低于 E0 | 同上，`I ≈ 0` | "差一点点"，护目镜提示所需电压 |
| 输出气罐满了 | 敞口：直接逸散，不进罐；封口：元件极化断电 | 不干活，也不会炸 |
| 电压过高 | `I` 线性上涨，`P = I²R` 飙升 | 几秒内到 180 °C 爆炸 |
| 反接 | `U < 0`，`|I|` 与正接相同 | 照样电解，电表读负数 |
| 液体沸腾（未来） | 温度 > 100 °C 时蒸汽粒子 | 视觉反馈 |

**输出满时选择"极化断电"而不是"继续通电烧水"**，是刻意的：真实的电解槽在气体排不出、极板被气泡覆盖时，槽电压会升高、电流会下降；这样既物理上讲得通，又避免玩家一挂机就炸家的挫败感。

### 3.8 数值设计（起步值，需实测）

方块：额定 80 W，热质量 3.0，散热 0.6 W/K，180 °C 爆炸。

| 配方 | 输入 | 输出 | E0 | R | Q |
| --- | --- | --- | --- | --- | --- |
| 水电解 | 250 mB 水 | 500 GU 氢气 + 250 GU 氧气 | 6.0 V | 3.0 Ω | 48.25 C |
| 盐水电解 | 250 mB 盐水 | 250 GU 氯气 + 250 GU 氢气 + 1 烧碱 | 5.0 V | 2.5 Ω | 96.5 C |
| 铜沉积 | 250 mB 硫酸铜溶液 | 1 铜粒 + 250 GU 氧气 | 2.0 V | 1.0 Ω | 48.25 C |
| 熔盐电解铝 | 4 氧化铝粉 + 250 mB 冰晶石 | 2 铝锭 + 750 GU 氧气 | 12.0 V | 5.0 Ω | 386 C，`superheated` |

（GU 是机巧新生的气体单位，1 KGU = 1000 GU。）

水电解的工况表（用它来验证"电压—速度—发热"的三方拉扯是否成立）：

| 槽电压 | 电流 | 功率 | 效率 η=E0/U | 每批耗时 | 结果 |
| --- | --- | --- | --- | --- | --- |
| 8 V | 0.67 A | 5.3 W | 75% | 72 s | 慢但省电、不发热 |
| 12 V | 2.0 A | 24 W | 50% | 24 s | 甜点 |
| 16 V | 3.3 A | 53 W | 37.5% | 14 s | 接近额定，开始升温 |
| 20 V | 4.7 A | 93 W | 30% | 10 s | 超额定，慢慢烧 |
| 26.4 V（太阳能板直连） | 6.8 A | 180 W | 23% | 7 s | **直接炸** |

最后一行是刻意的教学点：**电解槽是低压大电流设备**，太阳能板 26.4 V 直连必炸，得先过变压器降压（Power Grid 的变压器机制正好派上用场）。这条设计把"变压器"从装饰件变成了必需品。

### 3.9 与既有内容的配合

- **变压器**：主力用法。26.4 V → 8 V。
- **电热盆底（`basin_heater`）**：放在电解盆下面，给熔盐配方提供 `superheated`。它写的是 `BlazeBurnerBlock.HEAT_LEVEL` 方块状态，我们用 `BasinBlockEntity.getHeatLevelOf` 读就行。
- **气密管道 / 气罐 / 气体注入室（机巧新生）**：`GasCapabilities.BLOCK` 一挂，氢气氧气就能直接进 CCB 的管网；气体注入室还能反过来把气体当原料，形成"电解产氢 → 注气加工"的闭环。
- **电流表/电压表**：直接串/并在电线上，能看到实时读数。
- **漏斗 / 溜槽 / 注液器**：`IItemHandler` / `IFluidHandler` 能力齐全，和 Basin 的物流写法一致。
- **护目镜**：`IHaveGoggleInformation`，照 `HeaterBlockEntity.addToGoggleTooltip` 的写法。
- **JEI**：新分类，`CreateRecipeCategory<T>` 直接继承（我们的配方不是 `BasinRecipe`，所以不走 `BasinCategory`），气体槽直接用 CCB 的 `GasStackRenderer`，布局里再加一栏显示 E0/R/Q 和"12 V 时约 24 s"。

### 3.10 关于"接线位置"的取舍

曾经考虑过：必须**左右两边各贴一个接线器**才能工作，像真的电解槽那样"电流从一侧进、另一侧出"。查完 API 后否掉了：

1. **电学上没有区别。** `ProxyElectricBehaviour.getTerminal(index)` 是直接转发**主方块**的节点，`joinNetwork` 也是。所以两个接线器接的是同一对节点，第二个只是多了一个并联接入点，不会形成"进/出"两条独立回路。
2. **会造隐形失败。** 玩家贴一个接线器发现不工作，护目镜上也看不出原因——和 Power Grid 其它机器"随便贴哪面都行"的习惯冲突。
3. **极性判定本身是空的。** 我们已经把电解池做成奇对称（§3.2），反接一样电解，所以"左边必须是正极"没有玩法后果。
4. **模型想表达"两个电极"更简单。** 左右各加一块装饰性的石墨/铜板就行，不需要接线器参与判定。

最终规则：**一个接线器，贴四个水平面之一即可**（顶面留给投物品、底面朝地）。想禁止第二个接线器的话，`canConnect` 里扫一圈邻居有没有朝自己的 `DeviceConnectorBlock` 就能做到——但没必要，多贴一个只是浪费一个接线器，电路仍然正确。

---

## 4. 实现计划

### 4.1 类清单

```
content/basin/
  ElectrolysisBasinBlock.java          ~200 行  外形、接线柱、IBE、扳手、交互
  ElectrolysisBasinBlockEntity.java    ~500 行  储罐/储气/库存、电路、配方匹配、电荷、热、护目镜
  ElectrolysisWire.java                ~80 行   带分解电压的非线性元件
  ElectrolysisBasinRenderer.java       ~120 行  液面 + 极板 + 气泡（可选，P2）
recipe/
  ElectrolysisRecipe.java              ~220 行  配方 + Params + Serializer + TypeInfo
compat/jei/
  ElectrolysisCategory.java            ~130 行
index/
  EBBlocks / EBBlockEntities / EBRecipes / EBGases
data/
  EBRecipeGen.java / EBBlockStateGen.java / EBLangGen.java
```

### 4.2 分阶段

| 阶段 | 内容 | 完成判据 |
| --- | --- | --- |
| P0 ✅ | 方块 + BE + 注册 + 储液/储气罐 + 接线柱 + `ElectrolysisWire` + 三种气体注册 | 游戏里能放下、能接线、电表读得到电压电流；空盆时电流为 0 |
| P1 ✅ | 配方类型（CCB 气体参数 + 电学字段）+ 匹配 + 电荷累积 + 产物输出 | 放水、接 12 V，约 24 s 出 500 GU 氢气 |
| P2 ⬜ | 热学 + 爆炸 + 护目镜 + 粒子/声音 | 26 V 直连会在几秒内炸掉（热学与护目镜已随手做了，粒子/声音待补） |
| P3 ⬜ | JEI 分类 + 数据生成 + 掉落物/配方 | JEI 里能看到配方、气体产物及 E0/R/Q |
| P4 ⬜ | 内容扩展：盐水、铝、硫酸铜，数值调平 | 至少三条可玩链条 |

### 4.3 已经编译验证的骨架

四个最高风险点已经先写成代码，并用项目真实依赖跑过 `gradlew compileJava` 和 `gradlew build`（均成功，机巧新生作为硬依赖已经进 classpath）：

| 文件 | 验证了什么 |
| --- | --- |
| `content/basin/ElectrolysisWire.java` | 非线性元件接得上求解器：`ISolverHook.startIteration` + `addResidual` + 覆写 `conductance()/current()` |
| `recipe/ElectrolysisRecipeParams.java` | 在 CCB 的 `GasProcessingRecipeParams` 上再叠电学字段：`gasRecipeCodec(...)` 嵌进 group，JSON 依然平铺合法 |
| `recipe/ElectrolysisRecipe.java` | 继承 `GasProcessingRecipe`（气体校验 + 气体字段）并覆盖 `getMaxGasInputCount/OutputCount` |
| `recipe/ElectrolysisRecipeType.java` | 自定义 `RecipeSerializer` + `IRecipeTypeInfo` 的完整链路 |
| `index/EBGases.java` | 用 CCB 的 `CCBGasDeferredRegister` 在 `createcraftedbeginning:gas` 注册表里注册氢/氧/氯（普通 `DeferredRegister` 不行） |

也就是说"配方带气体 + 电压/电阻/电荷"这件事不是纸上推演，是真能编译的；剩下的都是常规机器代码。

**运行期也验证过一轮**（`mc_data_dump` 起了个无头服务端，18 秒启动完成，0 错误）：

- Mod 列表里出现 `Create Crafted Beginning 0.1.2`，硬依赖成立；
- 临时诊断代码（已删除）在 `ServerStartedEvent` 打印出 `[EBTAG] hydrogen in c:hydrogen = true`、`oxygen = true`、`chlorine = true`，即三种气体都注册成功、标签 JSON 也真的绑上了，注册名是 `electrolysisbasin:hydrogen`。

### 4.4 实现现状（P0 / P1 已落地）

```
content/basin/
  ElectrolysisBasinBlock.java          自有模型（Blockbench 导出），IAcceptConnector 只接受水平面
  ElectrolysisBasinBlockEntity.java    9+9 格、2+2 液罐、1+2 气罐、电路、配方、电荷、护目镜、NBT
  ElectrolysisWire.java                奇对称的分解电压折线
recipe/
  ElectrolysisRecipe.java              继承 CCB 的 GasProcessingRecipe
  ElectrolysisRecipeParams.java        gas_* + voltage/resistance/charge
  ElectrolysisRecipeType.java          DeferredRegister 注册类型与序列化器
index/
  EBBlocks / EBBlockEntities / EBCreativeModeTabs / EBGases / EBGasTags
data/
  data/electrolysisbasin/recipe/electrolysis/water_electrolysis.json   例：250 mB 水 → 500 GU H2 + 250 GU O2
  data/electrolysisbasin/loot_table/blocks/electrolysis_basin.json
  assets/electrolysisbasin/blockstates/electrolysis_basin.json        指向自有模型 electrolysisbasin:block/electrolysis_basin
  assets/electrolysisbasin/models/block/electrolysis_basin.json       由 Blockbench 的 block.json 转换（修正贴图命名空间）
  assets/electrolysisbasin/textures/block/electrolytic_basin.png      32×32，UV 仍是 0–16（Blockbench 导出惯例）
  assets/electrolysisbasin/models/item/electrolysis_basin.json
```

无头服务端实测（临时冒烟测试，已删除）：

- `electrolysisbasin:electrolysis_basin` 出现在方块/物品注册表，配方 `electrolysisbasin:electrolysis/water_electrolysis` 被解析成 `electrolysisbasin:electrolysis` 类型；
- 放下方块、灌 500 mB 水、跑 3 tick：方块实体正常构造，`getCurrentRecipe()` 命中了水电解配方，`outputBlocked = false`，输出气罐模拟灌 500 GU 氢气成功。

**还没做的**：JEI 分类、气泡/粒子与声音、（模型之外的）数据生成、更多配方。

### 4.5 技术风险

| 风险 | 说明 | 对策 |
| --- | --- | --- |
| 自定义配方参数 | 必须绕开 `BasinRecipe` 的泛型 | ✅ 已编译验证，见 4.3 |
| 求解器里的折线 | 折点附近可能震荡 | 断点加一点回滞（或在 E0 附近用 `softDelta` 平滑），必要时把阈值电流设一个下限 |
| 电荷积分时机 | 每 tick 只读一次 `current()`，而求解器内部有 micro-tick | 误差在 1 tick 量级，可接受；`wire.power()` 已是微 tick 平均 |
| 客户端同步 | 护目镜/渲染要 U、I、进度 | 节点电压由 Power Grid 自动同步；进度、配方 id 自己塞进 `sendData()`，10 tick 一次 |
| JEI 版本 | 本机是 19.27.0.340 | 照 Create 的 19.x 写法，别用新式 lookup API |

---

## 5. 已定的取舍与剩余问题

已定：

1. **气体**：直接吃机巧新生的气体系统，作为**硬依赖**（`createcraftedbeginning` 已进 `gradle.properties`、`build.gradle`、`neoforge.mods.toml`）。氢/氧/氯由本模组注册成 `electrolysisbasin:*` 气体，走 CCB 的管网、气罐、气体注入室。
2. **单槽单方块**：不做串联多槽，也不做多方块。方块内的 E0 / R 直接来自配方，电压匹配问题交给变压器解决。
3. **极性**：不做极性玩法。电解池是奇对称元件，反接照样电解（阴阳极互换，单槽产物不变），所以不设换向开关、不按极性分支配方。等以后真要做"电极材质"（铜阳极溶解、牺牲阳极）时再引入单向性——那时才需要区分阴阳极。

剩余：

4. **是否允许搅拌器/压机叠在上面**：v1 不允许（`canSurvive` 挡掉），避免和 Create 的加工配方语义冲突。
5. **气体标签**：要不要给氢/氧打上与 CCB 配方体系兼容的标签（例如能进气体注入室做还原气氛），这决定了产物除了装罐还有没有下游用途。

---

## 6. 依据（全部本机核对）

- Create 源码：`create-1.21.1-6.0.10-280-sources.jar`，已解包到 `.refs/create-src/`。引用行号均为该树。
  - `BasinBlockEntity.java`（容器、储罐、热量、`acceptOutputs`）
  - `BasinRecipe.java`（`apply` 静态流程）
  - `BasinOperatingBlockEntity.java`（上方操作器基类）
  - `ItemApplicationRecipeParams.java`（自定义配方参数范式）
  - `ProcessingRecipe.java` / `StandardProcessingRecipe.java`（配方骨架与 serializer）
- Power Grid：分支 `architectury-1.21.1/dev`（HEAD = 0.6.2），浅克隆到 `.refs/powergrid-src/`；发布 jar `power-grid-jCkPHjmP.jar` 用 `javap` 逐类核对过签名。
  - `ElectricBlockEntity.java`、`ElectricBehaviour.java`、`IElectricEntity.java`
  - `AbstractElectricWire.java`、`PNJunctionWire.java`（非线性元件范式）
  - `ThermalBehaviour.java`、`BasinHeaterBlockEntity.java`（最接近的先例）
  - `ResistanceValues.java`（附属模组的坑）
- 机巧新生（Create Crafted Beginning）：`createcraftedbeginning-0.1.2-sources.jar`（本地 jar 来自 mavenLocal，工程在 `C:\Projects\CreateCraftedBeginning`），解包到 `.refs/ccb-src/`。
  - `api/gas/Gas.java`、`GasBuilder.java`、`GasStack.java`、`GasRegistries.java`、`GasCapabilities.java`、`GasUnits.java`
  - `registry/gas/CCBGasDeferredRegister.java`、`CCBGases.java`（自带气体清单里没有氢/氧/氯）
  - `gas/behaviour/SmartGasTankBehaviour.java`（输出罐写法）
  - `recipe/gas/processing/GasProcessingRecipeParams.java`、`GasProcessingRecipe.java`（我们直接继承的两个基类）
  - `recipe/gas/GasRecipeData.java`（`gas_ingredients` / `gas_results` 字段名）
- 模组页面：[Create: Power Grid（Modrinth）](https://modrinth.com/mod/power-grid)、[MCMod 词条](https://www.mcmod.cn/class/21620.html)
- GitHub：[patryk3211/PowerGrid](https://github.com/patryk3211/PowerGrid)（`architectury-1.21.1/dev`）、[Chemiofitor4096/CreateCraftedBeginning](https://github.com/Chemiofitor4096/CreateCraftedBeginning)
