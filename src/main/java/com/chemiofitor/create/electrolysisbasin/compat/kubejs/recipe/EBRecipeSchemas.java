package com.chemiofitor.create.electrolysisbasin.compat.kubejs.recipe;

import java.util.List;

import com.chemiofitor.create.electrolysisbasin.recipe.ElectrolysisRecipeType;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;

import com.mojang.datafixers.util.Either;

import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import dev.latvian.mods.kubejs.recipe.RecipeKey;
import dev.latvian.mods.kubejs.recipe.component.FluidStackComponent;
import dev.latvian.mods.kubejs.recipe.component.IngredientComponent;
import dev.latvian.mods.kubejs.recipe.component.NumberComponent;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponent;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchema;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.util.IntBounds;

import net.ty.createcraftedbeginning.api.gas.GasStack;
import net.ty.createcraftedbeginning.recipe.gas.GasRecipeRequirement;

/**
 * 电解配方的 KubeJS schema：
 *
 * <pre>{@code
 * event.recipes.electrolysisbasin.electrolysis(
 *     [Fluid.of('minecraft:water', 250)],          // 输入：物品或流体
 *     [EBGas.of('createcraftedbeginning:steam', 500)], // 产出气体
 *     6.0, 3.0, 48.25                              // 分解电压 V / 槽电阻 Ω / 每批电荷 C
 * )
 * }</pre>
 *
 * 物品产物、气体原料是可选键，可以用 {@code .results([...])}、{@code .gasInputs([...])} 补。
 */
public final class EBRecipeSchemas {
	private EBRecipeSchemas() {
	}

	private static final RecipeComponent<Either<Ingredient, SizedFluidIngredient>> INPUT =
		IngredientComponent.INGREDIENT.instance().or(EBRecipeComponents.FLUID_INPUT.instance());

	private static final RecipeKey<List<Either<Ingredient, SizedFluidIngredient>>> INPUTS = INPUT.asList()
		.withBounds(IntBounds.OPTIONAL)
		.inputKey("ingredients")
		.optional(List.of())
		.alwaysWrite();

	private static final RecipeKey<List<FluidStack>> FLUID_RESULTS =
		FluidStackComponent.FLUID_STACK.instance().asList()
			.withBounds(IntBounds.OPTIONAL)
			.outputKey("fluid_results")
			.optional(List.of())
			.functionNames("fluidResults");

	private static final RecipeKey<List<GasStack>> GAS_RESULTS = EBRecipeComponents.GAS_OUTPUT.instance().asList()
		.withBounds(IntBounds.OPTIONAL)
		.outputKey("gas_results")
		.optional(List.of())
		.functionNames("gasOutputs");

	private static final RecipeKey<List<GasRecipeRequirement>> GAS_INPUTS = EBRecipeComponents.GAS_INPUT.instance().asList()
		.withBounds(IntBounds.OPTIONAL)
		.inputKey("gas_ingredients")
		.optional(List.of())
		.functionNames("gasInputs");

	private static final RecipeKey<List<ProcessingOutput>> RESULTS = EBRecipeComponents.ITEM_OUTPUT.instance().asList()
		.withBounds(IntBounds.OPTIONAL)
		.outputKey("results")
		.optional(List.of())
		.alwaysWrite();

	private static final RecipeKey<Double> VOLTAGE = NumberComponent.DOUBLE.otherKey("voltage")
		.optional(6.0)
		.functionNames("voltage");

	private static final RecipeKey<Double> RESISTANCE = NumberComponent.DOUBLE.otherKey("resistance")
		.optional(3.0)
		.functionNames("resistance");

	private static final RecipeKey<Double> CHARGE = NumberComponent.DOUBLE.otherKey("charge")
		.optional(48.25)
		.functionNames("charge");

	private static final RecipeKey<Double> MIN_TEMPERATURE = NumberComponent.DOUBLE.otherKey("min_temperature")
		.optional(0.0)
		.functionNames("minTemperature");

	public static void register(RecipeSchemaRegistry registry) {
		registry.register(ElectrolysisRecipeType.ID, new RecipeSchema(
			INPUTS, GAS_RESULTS, VOLTAGE, RESISTANCE, CHARGE, MIN_TEMPERATURE, RESULTS, FLUID_RESULTS, GAS_INPUTS)
			.constructor(INPUTS, GAS_RESULTS, VOLTAGE, RESISTANCE, CHARGE));
	}
}
