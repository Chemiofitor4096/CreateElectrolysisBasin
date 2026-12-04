package com.chemiofitor.create.electrolysisbasin.index;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;

import net.ty.createcraftedbeginning.api.gas.Gas;
import net.ty.createcraftedbeginning.api.gas.GasBuilder;
import net.ty.createcraftedbeginning.api.gas.GasHolder;
import net.ty.createcraftedbeginning.registry.gas.CCBGasDeferredRegister;

/**
 * 电解产物的气体。机巧新生（CCB）自带空气/蒸汽/药水气那一套，没有氢氧氯，所以由本模组注册。
 *
 * <p>注册表是 CCB 的 {@code createcraftedbeginning:gas}，必须用它的
 * {@link CCBGasDeferredRegister}，普通 DeferredRegister 在自定义注册表上不会被接受。
 *
 * <p>颜色取"特征色"而不是"常温下真实颜色"：氢气本是无色，但无色在 UI 里等于看不见，
 * 所以给极淡的青白；氧气取液氧的淡蓝；氯气取它标志性的黄绿。三者亮度/色相都拉开，
 * 在管道和气罐里一眼能认。
 */
public class EBGases {
	public static final CCBGasDeferredRegister GASES = new CCBGasDeferredRegister(CreateElectrolysisBasin.MODID);

	/** 氢：无色气体，取极淡青白，和氧气拉开明度差。 */
	public static final GasHolder<Gas, Gas> HYDROGEN = GASES.register("hydrogen",
			GasBuilder.builder().tint(0xE9F6FF).tag(EBGasTags.HYDROGEN));

	/** 氧：常温无色，取液氧的淡蓝（略深于氢，便于分辨）。 */
	public static final GasHolder<Gas, Gas> OXYGEN = GASES.register("oxygen",
			GasBuilder.builder().tint(0x9ED4FF).tag(EBGasTags.OXYGEN));

	/** 氯：标志性的黄绿色。有毒，不参与装备供气。 */
	public static final GasHolder<Gas, Gas> CHLORINE = GASES.register("chlorine",
			GasBuilder.builder().tint(0xC9E15C).usableInEquipment(false).tag(EBGasTags.CHLORINE));
}
