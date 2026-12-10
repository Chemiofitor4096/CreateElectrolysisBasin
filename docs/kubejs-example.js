// KubeJS 电解配方示例。放到 kubejs/server_scripts/ 下即可。
//
// event.recipes.electrolysisbasin.electrolysis(输入, 产出气体, 分解电压, 槽电阻, 每批电荷)
// 输入数组里可以混放物品和流体：Item.of('...') / '#tag' / Fluid.of('...', 数量)

ServerEvents.recipes(event => {
    // 水电解：500 mB 水 → 1000 GU 氢气 + 500 GU 氧气
    event.recipes.electrolysisbasin.electrolysis(
        [Fluid.of('minecraft:water', 1)],
        [
            CCBGas.of('createcraftedbeginning:steam', 1000),
            CCBGas.of('createcraftedbeginning:moist_air', 500)
        ],
        6.0,   // 分解电压 E0（V）
        3.0,   // 槽电阻 R（Ω）
        0.193  // 每批所需电荷（C），产量与电流成正比
    ).id('electrolysisbasin:kubejs_water')

    // 带物品产物的例子
    event.recipes.electrolysisbasin.electrolysis(
        [
            Fluid.of('minecraft:water', 1000),
            '#c:raw_materials/copper'
        ],
        [CCBGas.of('createcraftedbeginning:moist_air', 500)],
        8.0,
        4.5,
        96.5
    ).results([Item.of('minecraft:copper_ingot', 2)])
        .fluidResults([Fluid.of('minecraft:water', 100)])   // 流体产物
        .gasInputs([])
        .id('electrolysisbasin:kubejs_copper')
})
