package com.chemiofitor.create.electrolysisbasin.index;

import net.minecraft.tags.TagKey;
import net.ty.createcraftedbeginning.api.gas.Gas;
import net.ty.createcraftedbeginning.registry.CCBTags;

/**
 * 气体的标签。
 *
 * <p>用 {@code c:} 公共命名空间（{@link CCBTags#commonGasTag(String)} 等价于
 * {@code TagKey.create(gas registry, "c:" + path)}），这样别的模组按标签匹配气体时也能认出来。
 * 现阶段只做"能被识别"这一层，不建碱性/酸性之类的化学分类——还在开发初期。
 */
public class EBGasTags {
	public static final TagKey<Gas> HYDROGEN = CCBTags.commonGasTag("hydrogen");
	public static final TagKey<Gas> OXYGEN = CCBTags.commonGasTag("oxygen");
	public static final TagKey<Gas> CHLORINE = CCBTags.commonGasTag("chlorine");
}
