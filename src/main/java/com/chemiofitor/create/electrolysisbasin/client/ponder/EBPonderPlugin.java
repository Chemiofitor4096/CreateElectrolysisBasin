package com.chemiofitor.create.electrolysisbasin.client.ponder;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;

import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/**
 * Ponder 插件入口。场景注册在 {@link EBPonderScenes}，标签注册在 {@link EBPonderTags}。
 */
public class EBPonderPlugin implements PonderPlugin {
	@Override
	public String getModId() {
		return CreateElectrolysisBasin.MODID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		EBPonderScenes.register(helper);
	}

	@Override
	public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
		EBPonderTags.register(helper);
	}

	/**
	 * 场景里如果需要让方块实体先暂停/恢复（比如电解盆的电学 tick），在这里处理。
	 */
	@Override
	public void onPonderLevelRestore(PonderLevel ponderLevel) {
		// 目前没有需要恢复状态的自定义行为，留空即可。
	}
}
