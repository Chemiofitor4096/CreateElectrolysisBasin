package com.chemiofitor.create.electrolysisbasin.client.ponder;

import com.chemiofitor.create.electrolysisbasin.content.basin.ElectrolysisBasinBlockEntity;
import com.chemiofitor.create.electrolysisbasin.index.EBBlocks;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.tterrag.registrate.util.entry.ItemProviderEntry;
import com.tterrag.registrate.util.entry.RegistryEntry;

import net.createmod.ponder.api.ParticleEmitter;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import org.patryk3211.powergrid.PowerGrid;
import org.patryk3211.powergrid.collections.ModdedBlocks;
import org.patryk3211.powergrid.collections.ModdedItems;
import org.patryk3211.powergrid.ponder.base.PowerGridSceneBuilder;

/**
 * 场景注册
 */
public final class EBPonderScenes {
	private EBPonderScenes() {
	}

	public static void register(PonderSceneRegistrationHelper<ResourceLocation> helper) {
		PonderSceneRegistrationHelper<ItemProviderEntry<?, ?>> registrateHelper =
				helper.withKeyFunction(RegistryEntry::getId);

		registrateHelper.addStoryBoard(EBBlocks.ELECTROLYSIS_BASIN, "electrolysis_basin",
				EBPonderScenes::electrolysis, EBPonderTags.ELECTROLYSIS);

		registrateHelper.addStoryBoard(EBBlocks.ELECTROLYSIS_BASIN, "heating_electrolysis_basin",
				EBPonderScenes::heating, EBPonderTags.ELECTROLYSIS);

		registrateHelper.addStoryBoard(EBBlocks.REFRACTORY_ELECTROLYSIS_BASIN, "heating_electrolysis_basin",
				EBPonderScenes::heating, EBPonderTags.ELECTROLYSIS);
	}

	public static void electrolysis(SceneBuilder builder, SceneBuildingUtil util) {
		PowerGridSceneBuilder scene = new PowerGridSceneBuilder(builder);
		scene.title("electrolyze", "Electrolyzing Fluids with the Electrolysis Basin");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);
		scene.idle(5);

		BlockPos basin = util.grid().at(2, 2, 2);
		BlockPos funnel = basin.north();

		Selection fluid = util.select().fromTo(util.grid().at(3, 1, 2), util.grid().at(4, 3, 2));
		Selection gas = util.select().fromTo(util.grid().at(0, 1, 2), util.grid().at(1, 3, 2));
		Selection energy = util.select().fromTo(util.grid().at(2, 2, 3), util.grid().at(2, 1, 4));

		scene.world().showSection(util.select().fromTo(basin, basin.below()), Direction.DOWN);
		scene.idle(10);

		scene.overlay().showText(80)
				.attachKeyFrame()
				.text("A Electrolysis Basin can hold Items, Fluids and Gases for Processing")
				.pointAt(util.vector().blockSurface(basin, Direction.WEST))
				.placeNearTarget();
		scene.idle(90);

		scene.world().showSection(util.select().fromTo(funnel, funnel.below()), Direction.SOUTH);
		scene.overlay().showText(60)
				.attachKeyFrame()
				.text("It can not output automatically")
				.pointAt(util.vector().blockSurface(basin, Direction.WEST))
				.placeNearTarget();
		scene.idle(30);
		scene.world().createItemOnBeltLike(funnel.below(), Direction.SOUTH, new ItemStack(Items.GOLDEN_PICKAXE));
		scene.idle(40);
		scene.world().hideSection(util.select().fromTo(funnel, funnel.below()), Direction.NORTH);

		scene.idle(10);
		scene.world().showSection(fluid, Direction.DOWN);
		scene.idle(13);
		scene.world().setKineticSpeed(fluid, 64);
		scene.idle(10);

		scene.rotateCameraY(-180);
		scene.idle(53);

		scene.electric().connect(util.grid().at(2, 2, 3), 1, util.grid().at(2, 1, 4), 1);
		scene.electric().connect(util.grid().at(2, 2, 3), 0, util.grid().at(2, 1, 4), 0);
		scene.world().showSection(energy, Direction.DOWN);

		scene.idle(20);
		scene.overlay().showText(60)
				.attachKeyFrame()
				.text("Start working after connecting to the appropriate voltage")
				.pointAt(util.vector().topOf(basin))
				.placeNearTarget();
		scene.idle(20);
		scene.effects().emitParticles(basin.getCenter(), (world, x, y, z) -> {
			double surface = y + 2 / 16.0 + 1 / 32.0 + 0.8;

			double dx = x + 0.25 + world.random.nextDouble() * 0.5;
			double dz = z + 0.25 + world.random.nextDouble() * 0.5;
			world.addParticle(ParticleTypes.BUBBLE_POP, dx, surface, dz, 0, 0.02, 0);
		}, .5f, 120);
		scene.idle(130);
		Object f = new Object();
		Selection selection = util.select().fromTo(1, 1, 1, 4, 4, 4);
		scene.overlay().showOutline(PonderPalette.OUTPUT, f, selection, 20);
		scene.idle(20);
		scene.overlay().showText(60)
				.attachKeyFrame()
				.text("If there is no cover above, the gas will escape")
				.pointAt(util.vector().topOf(basin))
				.placeNearTarget();
		scene.idle(70);
		scene.world().setKineticSpeed(util.select().position(basin.above()), 64);
		scene.world().setKineticSpeed(gas, 64);
		scene.idle(10);
		scene.world().showSection(util.select().position(basin.above()), Direction.DOWN);
		scene.idle(10);
		scene.world().showSection(gas, Direction.DOWN);
		scene.idle(10);

		scene.rotateCameraY(180);

		scene.idle(60);
		scene.markAsFinished();
	}

	public static void heating(SceneBuilder builder, SceneBuildingUtil util) {
		PowerGridSceneBuilder scene = new PowerGridSceneBuilder(builder);
		scene.title("electrolyze_with_heating", "Electrolyzing with Heating");
		scene.configureBasePlate(0, 0, 5);
		scene.world().showSection(util.select().layer(0), Direction.UP);
		scene.idle(5);

		BlockPos CBasin = util.grid().at(3, 2, 2);
		BlockPos RBasin = util.grid().at(1, 2, 2);

		scene.world().showSection(util.select().fromTo(CBasin, CBasin.below()), Direction.DOWN);
		scene.idle(5);
		scene.world().showSection(util.select().fromTo(RBasin, RBasin.below()), Direction.DOWN);
		scene.idle(10);

		scene.overlay().showText(80)
				.attachKeyFrame()
				.text("The basin tracks its own temperature: current heats it, and it cools down again when the power is cut");
		scene.idle(90);

		BlockState heater = ModdedBlocks.BASIN_HEATER.getDefaultState();
		BlockState burner = AllBlocks.BLAZE_BURNER.getDefaultState()
				.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING);

		scene.world().setBlock(CBasin.below(), heater, true);
		scene.idle(5);
		scene.world().setBlock(RBasin.below(), burner, true);
		scene.idle(15);

		scene.overlay().showText(60)
				.attachKeyFrame()
				.text("The Burner and Heater can also provide heat for basins")
				.pointAt(util.vector().blockSurface(CBasin.below(), Direction.WEST))
				.placeNearTarget();
		scene.idle(70);

		scene.world().setBlock(CBasin.below(), heater.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED), true);
		scene.idle(5);
		scene.world().setBlock(RBasin.below(), burner.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED), true);
		scene.idle(15);

		scene.overlay().showText(60)
				.attachKeyFrame()
				.text("The Refractory Electrolysis Basin can withstand a higher maximum temperature")
				.pointAt(util.vector().blockSurface(RBasin, Direction.WEST))
				.placeNearTarget();
		scene.idle(70);

		scene.idle(60);
		scene.markAsFinished();
	}
}
