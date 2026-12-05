package com.chemiofitor.create.electrolysisbasin.client;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;
import com.chemiofitor.create.electrolysisbasin.client.ponder.EBPonderPlugin;

import net.createmod.ponder.foundation.PonderIndex;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * 客户端初始化：把 Ponder 插件挂进 Create 的 Ponder 索引。
 * 之后新写的场景只要在 {@link com.chemiofitor.create.electrolysisbasin.client.ponder.EBPonderScenes}
 * 里注册即可，不用再动这里。
 */
@EventBusSubscriber(modid = CreateElectrolysisBasin.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class EBClientSetup {
	private EBClientSetup() {
	}

	@SubscribeEvent
	public static void onClientSetup(FMLClientSetupEvent event) {
		PonderIndex.addPlugin(new EBPonderPlugin());
	}
}
