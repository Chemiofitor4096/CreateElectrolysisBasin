# 配方接入 / API 声明

> 适用版本：0.3.0。机器本身不暴露 Java API——所有内容都通过**配方**接入，
> 配方可以写在数据包里，也可以用 KubeJS 生成。

## 1. 唯一的接入点：`electrolysisbasin:electrolysis`

```json
{
  "type": "electrolysisbasin:electrolysis",
  "ingredients": [
    { "type": "neoforge:single", "fluid": "minecraft:water", "amount": 250 },
    { "item": "minecraft:raw_copper" }
  ],
  "results": [
    { "id": "minecraft:copper_ingot", "count": 1, "chance": 1.0 },
    { "id": "minecraft:water", "amount": 100 }
  ],
  "fluid_results": [
    { "id": "minecraft:water", "amount": 50 }
  ],
  "gas_ingredients": [
    { "ingredient": { "gas": "createcraftedbeginning:steam" }, "amount": 100 }
  ],
  "gas_results": [
    { "id": "createcraftedbeginning:steam", "amount": 100 }
  ],
  "voltage": 6.0,
  "resistance": 3.0,
  "charge": 1.0,
  "min_temperature": 30.0
}
```

上面这份是经过实际加载验证的完整示例（物品、流体、气体四种字段同时出现）。

## 2. 字段表

| 字段 | 类型 | 必填 | 默认 | 说明 |
| --- | --- | --- | --- | --- |
| `ingredients` | 列表 | 否 | `[]` | 物品 **或** 流体原料，可混合。物品写成 `{"item": "..."}` / `{"tag": "..."}`；流体写成 `{"type": "neoforge:single", "fluid": "...", "amount": n}` |
| `results` | 列表 | 否 | `[]` | 产物，物品与流体**写在同一个数组里**：物品用 `{"id": "...", "count": n, "chance": c}`（`count` 1–99、`chance` 0–1），流体用 `{"id": "...", "amount": n}`（带 `amount` 的条目会被识别为流体） |
| `fluid_results` | 列表 | 否 | `[]` | 流体产物的另一种写法，等价于在 `results` 里写 `{"id": "...", "amount": n}`；解码时并入 `results` |
| `gas_ingredients` | 列表 | 否 | `[]` | 气体原料：`{"ingredient": {"gas": "<gas id>"}, "amount": n}`，气体来自机巧新生的气体注册表 |
| `gas_results` | 列表 | 否 | `[]` | 气体产物：`{"id": "<gas id>", "amount": n}` |
| `voltage` | double | 否 | `6.0` | 分解电压 E0（V），槽电压低于它不导电 |
| `resistance` | double | 否 | `3.0` | 槽电阻 R（Ω），必须 > 0 |
| `charge` | double | 否 | `48.25` | 产出一批所需电荷（C），必须 > 0；产量速度 = `\|I\| / charge` |
| `min_temperature` | double | 否 | `0.0` | 最低工作温度（°C），低于它只通流加热、不产出 |

数量上限：物品原料 4 种、物品产物 4 种、流体各 2 种、气体各 3 种（`ElectrolysisRecipe` 的 `getMax*Count`）。

## 3. 匹配与产出规则

1. **配方选择**：所有内容匹配的配方里取 `voltage` 最高的一条，所以"更专用的配方"可以用更高的 E0 覆盖通用配方；
2. **内容匹配**：物品/流体/气体原料都要够用；并且输入罐里**不能有配方用不上的流体或气体**（防止"熔岩 + 水只电解水"）;
3. **温度**：`min_temperature` 不影响匹配，只影响产出——温度不够时电流照常通过并加热，护目镜显示"温度不足"；
4. **连续产出**：每 tick 推进 `|I| × dt / charge` 的批次进度，产物与原料按比例结算成整数；输入里只要还剩 1 单位就继续匹配；
5. **输出堵塞**：每 tick 先模拟容量，放不下就暂停整 tick（不扣料、不推进）；气体在敞口时直接逸散，不占罐。

## 4. 机器侧的契约

| 契约 | 内容 |
| --- | --- |
| 物品/流体/气体能力 | 六个面全部开放，输入罐与输出罐分开；输入侧接受玩家/管道投放，输出侧禁止插入 |
| `electrolysisbasin:gas_seals` | 放在盆正上方的方块标签。命中标签的方块视为"封口"，产出的气体进罐而不是逸散 |
| 敞口判定 | 上方方块不是满碰撞箱且不在 `gas_seals` 里 → 逸散，同时输出罐里的存量也会持续排空 |
| 温度来源 | `I²R` 自热 + 盆下方带 `BlazeBurnerBlock.HEAT_LEVEL` 属性的方块（烈焰人燃烧室、交错电网的工作盆加热器），后者按配置注入功率 |
| 温度去向 | 盆正下方的旋风人冷却器（CHILLED）按配置注入负功率，可以把温度拉到环境温度以下，最低到配置的 `minTemperature` |

## 5. KubeJS 写法（推荐）

```js
ServerEvents.recipes(event => {
    event.recipes.electrolysisbasin.electrolysis(
        [Fluid.of('minecraft:water', 250), 'minecraft:raw_copper'],
        [CCBGas.of('createcraftedbeginning:steam', 500)],
        6.0,    // E0
        3.0,    // R
        1.0     // charge
    )
    .results([Item.of('minecraft:copper_ingot', 2)])
    .minTemperature(120)
    .id('mypack:copper_from_brine')
})
```

- 气体用机巧新生的 `CCBGas.of(id, amount)`；本模组也注册了一个等价别名 `EBGas`，行为相同；
- `.results([...])` 追加物品产物，`.fluidResults([Fluid.of(...)])` 追加流体产物，`.gasInputs([...])` 追加气体原料，`.minTemperature(x)` 设置最低温度；
- 完整示例见 [kubejs-example.js](kubejs-example.js)。

## 6. 兼容性声明

- 0.x 期间配方字段随机器迭代可能调整，升级时请对照本文件；
- 机器不注册自己的气体，配方里的气体 ID 由机巧新生（或依赖它的模组）提供；
- 若后续引入 Java API（自定义机器档位等），会在这里补充说明。
