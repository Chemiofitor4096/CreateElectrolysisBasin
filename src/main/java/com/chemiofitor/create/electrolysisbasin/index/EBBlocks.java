package com.chemiofitor.create.electrolysisbasin.index;

import com.chemiofitor.create.electrolysisbasin.content.basin.BasinTier;
import com.chemiofitor.create.electrolysisbasin.content.basin.ElectrolysisBasinBlock;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

import static com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin.REGISTRATE;
import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

public class EBBlocks {
	public static final BlockEntry<ElectrolysisBasinBlock> ELECTROLYSIS_BASIN = REGISTRATE
		.block("electrolysis_basin", p -> new ElectrolysisBasinBlock(p, BasinTier.STANDARD))
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.noOcclusion()
			.mapColor(MapColor.COLOR_GRAY))
		.transform(pickaxeOnly())
		// 方块状态和物品模型是手写的（自定义盆形模型），这里不给 Registrate 生成，
		// 否则它会按方块 id 去找 block/electrolysis_basin 贴图并覆盖我们的模型。
		.blockstate((ctx, provider) -> {
		})
		.item()
		.model((ctx, provider) -> {
		})
		.build()
		.register();

	public static final BlockEntry<ElectrolysisBasinBlock> REFRACTORY_ELECTROLYSIS_BASIN = REGISTRATE
		.block("refractory_electrolysis_basin", p -> new ElectrolysisBasinBlock(p, BasinTier.REFRACTORY))
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.noOcclusion()
			.mapColor(MapColor.COLOR_GRAY))
		.transform(pickaxeOnly())
		.blockstate((ctx, provider) -> {
		})
		.item()
		.model((ctx, provider) -> {
		})
		.build()
		.register();

	public static void register() {
	}
}
