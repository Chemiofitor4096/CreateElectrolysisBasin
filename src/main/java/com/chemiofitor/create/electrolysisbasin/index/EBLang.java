package com.chemiofitor.create.electrolysisbasin.index;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;

import net.createmod.catnip.lang.Lang;
import net.createmod.catnip.lang.LangBuilder;

/**
 * 翻译/护目镜文本的小助手。
 *
 * <p>{@link LangBuilder#translate(String, Object...)} 会自动把 namespace 拼在 key 前面，
 * 所以代码里写 {@code "gui.voltage"}，语言文件里就是 {@code electrolysisbasin.gui.voltage}。
 *
 * <p>护目镜必须用 {@code forGoggles(...)} 输出：它会按 indent 补前导空格，
 * 否则文字会顶到图标上（交错电网的机器都是这么写的）。
 */
public class EBLang {
	private EBLang() {
	}

	public static LangBuilder translate(String key, Object... args) {
		return Lang.builder(CreateElectrolysisBasin.MODID)
			.translate(key, args);
	}

	public static LangBuilder text(String literal) {
		return Lang.builder(CreateElectrolysisBasin.MODID)
			.text(literal);
	}

	public static LangBuilder number(double value) {
		return text(String.format("%.2f", value));
	}
}
