package com.chemiofitor.create.electrolysisbasin.client.ponder;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;
import com.chemiofitor.create.electrolysisbasin.index.EBBlocks;

import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder 索引里的分组标签。
 *
 * <p>标题和描述的英文默认值在这里给，中文翻译写在
 * {@code electrolysisbasin.ponder.tag.electrolysis} 和 {@code ...description}。
 */
public final class EBPonderTags {
	public static final ResourceLocation ELECTROLYSIS =
		ResourceLocation.fromNamespaceAndPath(CreateElectrolysisBasin.MODID, "electrolysis");

	private EBPonderTags() {
	}

	public static void register(PonderTagRegistrationHelper<ResourceLocation> helper) {
		helper.registerTag(ELECTROLYSIS)
			.addToIndex()
			.item(EBBlocks.ELECTROLYSIS_BASIN.get(), true, true)
			.title("Electrolysis")
			.description("Components which turn electricity into chemical products")
			.register();

		helper.addToTag(ELECTROLYSIS)
				.add(EBBlocks.ELECTROLYSIS_BASIN.getId())
				.add(EBBlocks.REFRACTORY_ELECTROLYSIS_BASIN.getId());
	}
}
