package com.chemiofitor.create.electrolysisbasin.index;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * 方块标签。
 *
 * <p>{@code electrolysisbasin:gas_seals}：放在电解盆正上方时算"封口"的方块。
 * 默认只放了机巧新生的气密设备（泵 / 管 / 阀 / 罐等）——它们的碰撞箱不是满立方体，
 * 但气密性上应该把盆口封住，而不是被当成敞口导致气体逸散。
 */
public class EBTags {
	public static final TagKey<Block> GAS_SEALS = BlockTags.create(
		ResourceLocation.fromNamespaceAndPath(CreateElectrolysisBasin.MODID, "gas_seals"));

	private EBTags() {
	}
}
