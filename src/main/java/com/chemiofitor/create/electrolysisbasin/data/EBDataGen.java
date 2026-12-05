package com.chemiofitor.create.electrolysisbasin.data;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * datagen 入口。目前只生成英文语言文件，用 {@code gradlew runData} 跑，
 * 输出到 {@code src/generated/resources}（已加入资源目录并提交到仓库）。
 */
@EventBusSubscriber(modid = CreateElectrolysisBasin.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EBDataGen {
	private EBDataGen() {
	}

	@SubscribeEvent
	public static void gatherData(GatherDataEvent event) {
		event.getGenerator().addProvider(
			event.includeClient(),
			new EBPonderLangGen(event.getGenerator().getPackOutput()));
	}
}
