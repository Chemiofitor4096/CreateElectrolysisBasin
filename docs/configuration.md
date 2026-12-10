# 配置使用指南

> 适用版本：0.3.0。所有可调参数都在**服务端**配置里，客户端不需要改。

## 1. 文件位置

```
<游戏目录>/config/electrolysisbasin-server.toml
```

- 首次启动时自动生成；
- 属于 NeoForge 的 server 配置：**改完需要重启世界/服务器**；
- 单人游戏里 integrated server 与客户端同进程，配置一样生效；
- 专用服务器上客户端拿不到这个配置，物品 tooltip 会退回代码里的默认值（不影响实际运行）。

## 2. 参数一览

### `[heat]`

| 键 | 默认 | 说明 |
| --- | --- | --- |
| `blazeBurnerKindledWatts` | `50.0` | 盆下方烈焰人燃烧室处于 KINDLED 时注入的功率（W） |
| `blazeBurnerSeethingWatts` | `120.0` | SEETHING 时注入的功率（W） |
| `continuousOutput` | `true` | `true` 每 tick 连续产出；`false` 退回整批产出（攒满 charge 才出一批） |
| `coolingSourceWatts` | `120.0` | 正下方冷源（旋风人冷却器处于 CHILLED）注入的**负功率**（W） |
| `minTemperature` | `-100.0` | 冷却能把机器拉到的最低温度（°C），接近时自动节流，必须高于绝对零度 |

### `[electrolysis_basin]` / `[refractory_electrolysis_basin]`

两台机器各有一份，键名相同：

| 键 | 标准盆默认 | 耐热盆默认 | 说明 |
| --- | --- | --- | --- |
| `overheatTemperature` | `250.0` | `800.0` | 过热点（°C），持续超过会爆炸 |
| `thermalMass` | `3.0` | `10.0` | 热质量，只影响升降温快慢，不影响平衡温度 |
| `dissipationFactor` | `0.55` | `0.30` | 散热系数，决定平衡温度与安全功率 |
| `outputScale` | `1.0` | `1.0` | 产量倍率，等价于把配方的 `charge` 缩小 |

储罐容量（2×1000 mB 液体、3×1000 L 气体）、槽位数量、接线柱这些是**代码级参数**，不在配置里。

## 3. 背后的公式

```
平衡温度   T_eq ≈ 环境温度 + 功率 P / dissipationFactor
安全功率   P_max = (overheatTemperature − 环境温度) × dissipationFactor
时间常数   τ ≈ thermalMass × 20 / dissipationFactor   （单位：tick）
```

默认值下的参考点：

| 机器 | P_max | 80 W 时的平衡温度 | 150 W 时的平衡温度 |
| --- | --- | --- | --- |
| 标准盆 | ≈ 125 W | ≈ 165 °C | 会过热 |
| 耐热盆 | ≈ 233 W | ≈ 287 °C | ≈ 520 °C |

## 4. 常见调整

**让标准盆更安全**
```toml
[electrolysis_basin]
overheatTemperature = 200.0   # 安全功率降到约 98 W
```

**让耐热盆升温更快**
```toml
[refractory_electrolysis_basin]
thermalMass = 6.0             # 时间常数从 ~33 秒降到 ~20 秒
```

**整体提高产量**
```toml
[refractory_electrolysis_basin]
outputScale = 2.0             # 等价于把 charge 减半
```

**关掉连续产出（回到 0.2.0 之前的整批模式）**
```toml
[heat]
continuousOutput = false
```

**用冷却器压住温度**
```toml
[heat]
coolingSourceWatts = 120.0    # 盆正下方放一台 CHILLED 的旋风人冷却器即可
```
冷却按负功率处理，参与同一个热学公式（`T_eq = 环境温度 + 净功率 / 散热系数`），所以：
- 标准盆 93 W 电功率 + 120 W 冷却 → 净功率为负，温度会一路降到 `minTemperature`（默认 −100 °C）；
- 耐热盆在 150 W 时可以用 60 W 冷却把平衡温度从 ~520 °C 压到 ~320 °C；
- 冷却可以低于环境温度；接近 `minTemperature` 时会按剩余温差自动减小冷却功率，不会越过下限；
- 移除冷却器后，机器会按正常散热公式自己回到环境温度。

**只靠外热预热、不用大电流**
```toml
[heat]
blazeBurnerSeethingWatts = 200.0   # 耐热盆 200 W 单独就能到 ~690 °C
```

## 5. 注意事项

1. `overheatTemperature` 与 `dissipationFactor` 一起决定"安全功率"，只改过热点会把可用功率区间拉得很宽；
2. `thermalMass` 调到很小会让温度瞬间跟随功率，容易在电压波动时反复过热/冷却；
3. `outputScale` 作用在进度推进速度上，不会改变单批的产物数量，也不影响 `min_temperature` 门槛；
4. 改动 `continuousOutput` 会同时改变原料匹配的条件（连续模式只要求 1 单位原料，整批模式要求一整批）；
5. tooltip 里显示的"过热点 / 最大功率 / 容量"在单人游戏里读的是实际配置，专用服务器客户端读的是默认值。
