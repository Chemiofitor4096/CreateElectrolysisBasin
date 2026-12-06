package com.chemiofitor.create.electrolysisbasin.index;

import com.chemiofitor.create.electrolysisbasin.content.basin.ElectrolysisBasinBlockEntity;
import com.chemiofitor.create.electrolysisbasin.content.basin.ElectrolysisBasinRenderer;
import com.tterrag.registrate.util.entry.BlockEntityEntry;

import static com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin.REGISTRATE;

public class EBBlockEntities {
	public static final BlockEntityEntry<ElectrolysisBasinBlockEntity> ELECTROLYSIS_BASIN = REGISTRATE
		.blockEntity("electrolysis_basin", ElectrolysisBasinBlockEntity::new)
		.validBlocks(EBBlocks.ELECTROLYSIS_BASIN, EBBlocks.REFRACTORY_ELECTROLYSIS_BASIN)
		.renderer(() -> ElectrolysisBasinRenderer::new)
		.register();

	public static void register() {
	}
}
