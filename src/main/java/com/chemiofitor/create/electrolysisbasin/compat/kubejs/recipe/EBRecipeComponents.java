package com.chemiofitor.create.electrolysisbasin.compat.kubejs.recipe;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.codec.CreateCodecs;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import dev.latvian.mods.kubejs.recipe.RecipeScriptContext;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentType;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;
import dev.latvian.mods.kubejs.recipe.component.SimpleRecipeComponent;
import dev.latvian.mods.kubejs.recipe.component.SizedFluidIngredientComponent;
import dev.latvian.mods.kubejs.util.JsonUtils;
import dev.latvian.mods.rhino.type.TypeInfo;

import net.ty.createcraftedbeginning.api.gas.GasStack;
import net.ty.createcraftedbeginning.compat.kubejs.recipe.GasRecipeValue;
import net.ty.createcraftedbeginning.recipe.gas.GasRecipeRequirement;

/**
 * KubeJS 侧的自定义配方组件：气体、流体原料、物品产物。
 *
 * <p>组件 id 用本模组的命名空间，避免和机巧新生自己的组件冲突。
 */
public final class EBRecipeComponents {
	private EBRecipeComponents() {
	}

	/** 组件 id 只在这里生成，避免和 {@code EBRecipeSchemas} 的静态初始化互相依赖。 */
	static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(CreateElectrolysisBasin.MODID, path);
	}

	public static final RecipeComponentType<GasStack> GAS_OUTPUT = RecipeComponentType.unit(
		id("gas_output"),
		type -> new SimpleRecipeComponent<>(type, GasStack.CODEC, TypeInfo.of(EBGasValue.class)) {
			@Override
			public GasStack wrap(RecipeScriptContext cx, Object from) {
				if (from instanceof EBGasValue gas)
					return gas.asStack();
				// 机巧新生自己的 CCBGas.of(...) 也要能用
				if (from instanceof GasRecipeValue gas)
					return gas.asStack();
				if (from instanceof GasStack gas)
					return gas.copy();
				return codec().parse(cx.ops().json(), JsonUtils.of(cx.cx(), from))
					.getOrThrow(error -> new IllegalStateException("Failed to decode gas output: " + error));
			}
		});

	public static final RecipeComponentType<GasRecipeRequirement> GAS_INPUT = RecipeComponentType.unit(
		id("gas_ingredient"),
		type -> new SimpleRecipeComponent<>(type, GasRecipeRequirement.CODEC, TypeInfo.of(EBGasValue.class)) {
			@Override
			public GasRecipeRequirement wrap(RecipeScriptContext cx, Object from) {
				if (from instanceof EBGasValue gas)
					return gas.asIngredient();
				if (from instanceof GasRecipeValue gas)
					return gas.asIngredient();
				if (from instanceof GasRecipeRequirement requirement)
					return requirement;
				return codec().parse(cx.ops().json(), JsonUtils.of(cx.cx(), from))
					.getOrThrow(error -> new IllegalStateException("Failed to decode gas ingredient: " + error));
			}
		});

	public static final RecipeComponentType<SizedFluidIngredient> FLUID_INPUT = RecipeComponentType.unit(
		id("fluid_ingredient"),
		type -> new SizedFluidIngredientComponent(type, CreateCodecs.FLAT_SIZED_FLUID_INGREDIENT_WITH_TYPE, false));

	public static final RecipeComponentType<ProcessingOutput> ITEM_OUTPUT = RecipeComponentType.unit(
		id("processing_output"),
		ProcessingOutputComponent::new);

	public static void register(RecipeComponentTypeRegistry registry) {
		registry.register(GAS_OUTPUT);
		registry.register(GAS_INPUT);
		registry.register(FLUID_INPUT);
		registry.register(ITEM_OUTPUT);
	}
}
