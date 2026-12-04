package com.chemiofitor.create.electrolysisbasin.index;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin.MODID;
import static com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin.REGISTRATE;

public class EBCreativeModeTabs {
	private static final DeferredRegister<CreativeModeTab> TABS =
		DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

	public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
		() -> CreativeModeTab.builder()
			.title(Component.translatable("itemGroup.electrolysisbasin.main"))
			.icon(() -> EBBlocks.ELECTROLYSIS_BASIN.asStack())
			.displayItems(REGISTRATE.getAll(Registries.ITEM))
			.build());

	public static void register(IEventBus modEventBus) {
		TABS.register(modEventBus);
	}
}
