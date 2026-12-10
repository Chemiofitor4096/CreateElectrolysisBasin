package com.chemiofitor.create.electrolysisbasin.data;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;
import com.chemiofitor.create.electrolysisbasin.client.ponder.EBPonderPlugin;

import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

/**
 * 英文语言文件生成器。
 *
 * <p>2026-12-05 起，{@code assets/electrolysisbasin/lang/en_us.json} 由 datagen 生成
 * （{@code gradlew runData}），中文仍然手写在 {@code src/main/resources/.../lang/zh_cn.json}。
 *
 * <p>Ponder 的场景文本由场景代码里的英文默认值提供：datagen 期间不会触发
 * {@code FMLClientSetupEvent}，所以这里手动把插件挂进 {@link PonderIndex} 再导出
 * （和 Create 的 {@code CreateDatagen.providePonderLang} 同一做法）。
 */
public class EBPonderLangGen extends LanguageProvider {
	public EBPonderLangGen(PackOutput output) {
		super(output, CreateElectrolysisBasin.MODID, "en_us");
	}

	@Override
	protected void addTranslations() {
		add("itemGroup.electrolysisbasin.main", "Create Electrolysis Basin");
		add("block.electrolysisbasin.electrolysis_basin", "Electrolysis Basin");
		add("block.electrolysisbasin.refractory_electrolysis_basin", "Refractory Electrolysis Basin");
		add("electrolysisbasin.recipe.electrolysis", "Electrolysis");

		add("electrolysisbasin.gui.header", "Electrolysis Basin");
		add("electrolysisbasin.gui.no_recipe", "No matching electrolyte");
		add("electrolysisbasin.gui.blocked", "Output is full");
		add("electrolysisbasin.gui.contents", "Contents:");
		add("electrolysisbasin.gui.venting", "Gas venting");
		add("electrolysisbasin.gui.cell", "Electrolysis cell:");
		add("electrolysisbasin.gui.cell.voltage", "Voltage %s V");
		add("electrolysisbasin.gui.cell.resistance", "Resistance %s \u03a9");
		add("electrolysisbasin.gui.cold", "Too cold: needs %s °C");
		add("electrolysisbasin.tooltip.overheat", "Overheat temperature:");
		add("electrolysisbasin.tooltip.fluid_capacity", "Fluid capacity:");
		add("electrolysisbasin.tooltip.gas_capacity", "Gas capacity:");

		add("electrolysisbasin.jei.cell", "Cell voltage %s V  resistance %s \u03a9");

		add("gas.electrolysisbasin.hydrogen", "Hydrogen");
		add("gas.electrolysisbasin.oxygen", "Oxygen");
		add("gas.electrolysisbasin.chlorine", "Chlorine");

		PonderIndex.addPlugin(new EBPonderPlugin());
		PonderIndex.getLangAccess().provideLang(CreateElectrolysisBasin.MODID, this::add);
	}
}
