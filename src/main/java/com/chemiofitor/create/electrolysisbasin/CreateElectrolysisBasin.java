package com.chemiofitor.create.electrolysisbasin;

import com.chemiofitor.create.electrolysisbasin.index.EBBlockEntities;
import com.chemiofitor.create.electrolysisbasin.index.EBGases;
import com.chemiofitor.create.electrolysisbasin.index.EBBlocks;
import com.chemiofitor.create.electrolysisbasin.index.EBCreativeModeTabs;
import com.chemiofitor.create.electrolysisbasin.recipe.ElectrolysisRecipeType;
import com.simibubi.create.foundation.data.CreateRegistrate;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

import net.ty.createcraftedbeginning.api.gas.GasCapabilities;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Mod(CreateElectrolysisBasin.MODID)
public final class CreateElectrolysisBasin {
	public static final String MODID = "electrolysisbasin";
	public static final Logger LOGGER = LoggerFactory.getLogger("ElectrolysisBasin");

	public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(MODID);

	public CreateElectrolysisBasin(IEventBus modEventBus, ModContainer modContainer) {
		EBCreativeModeTabs.register(modEventBus);

		REGISTRATE.registerEventListeners(modEventBus);
		REGISTRATE.defaultCreativeTab(EBCreativeModeTabs.MAIN, "main_tab");

		// 气体注册表是机巧新生的 createcraftedbeginning:gas，必须用它自己的 DeferredRegister
		EBGases.GASES.register(modEventBus);

		// 和交错电网一样：方块实现 IHaveElectricProperties，物品 tooltip 由这里挂上
		REGISTRATE.setTooltipModifierFactory(item -> {
			if (item instanceof net.minecraft.world.item.BlockItem blockItem
				&& blockItem.getBlock() instanceof org.patryk3211.powergrid.electricity.info.IHaveElectricProperties properties)
				return new com.chemiofitor.create.electrolysisbasin.content.basin.ElectrolysisBasinTooltip(properties);
			return com.simibubi.create.foundation.item.TooltipModifier.EMPTY;
		});

		EBBlocks.register();
		EBBlockEntities.register();
		ElectrolysisRecipeType.register(modEventBus);

		modContainer.registerConfig(net.neoforged.fml.config.ModConfig.Type.SERVER, EBConfig.SPEC);

		modEventBus.addListener(CreateElectrolysisBasin::registerCapabilities);

		LOGGER.info("Create Electrolysis Basin loaded.");
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EBBlockEntities.ELECTROLYSIS_BASIN.get(),
			(be, side) -> be.itemCapability);
		event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, EBBlockEntities.ELECTROLYSIS_BASIN.get(),
			(be, side) -> be.fluidCapability);
		event.registerBlockEntity(GasCapabilities.BLOCK, EBBlockEntities.ELECTROLYSIS_BASIN.get(),
			(be, side) -> be.gasCapability);
	}
}
