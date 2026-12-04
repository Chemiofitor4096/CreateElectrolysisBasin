package com.chemiofitor.create.electrolysisbasin.index;

import com.chemiofitor.create.electrolysisbasin.content.basin.ElectrolysisBasinBlock;
import com.simibubi.create.foundation.data.SharedProperties;
import com.tterrag.registrate.util.entry.BlockEntry;

import net.minecraft.world.level.material.MapColor;

import static com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin.REGISTRATE;
import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

public class EBBlocks {
	public static final BlockEntry<ElectrolysisBasinBlock> ELECTROLYSIS_BASIN = REGISTRATE
		.block("electrolysis_basin", ElectrolysisBasinBlock::new)
		.initialProperties(SharedProperties::softMetal)
		.properties(p -> p.noOcclusion()
			.mapColor(MapColor.COLOR_GRAY))
		.transform(pickaxeOnly())
		.simpleItem()
		.register();

	public static void register() {
	}
}
