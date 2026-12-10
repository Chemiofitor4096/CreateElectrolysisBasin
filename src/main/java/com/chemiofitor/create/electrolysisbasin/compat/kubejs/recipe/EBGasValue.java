package com.chemiofitor.create.electrolysisbasin.compat.kubejs.recipe;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;

import net.minecraft.resources.ResourceLocation;

import net.ty.createcraftedbeginning.api.gas.Gas;
import net.ty.createcraftedbeginning.api.gas.GasRegistries;
import net.ty.createcraftedbeginning.api.gas.GasStack;
import net.ty.createcraftedbeginning.recipe.gas.GasRecipeRequirement;

/**
 * 脚本里表示一份气体：{@code EBGas.of("createcraftedbeginning:steam", 500)}。
 *
 * <p>输出用 {@link #asStack()}，输入用 {@link #asIngredient()}。
 */
public record EBGasValue(String id, long amount) {
	public EBGasValue {
		ResourceLocation.parse(id);
		if (amount <= 0)
			throw new IllegalArgumentException("Gas amount must be positive; got " + amount + " GU for gas '" + id + "'.");
	}

	public static EBGasValue of(String id, long amount) {
		return new EBGasValue(id, amount);
	}

	public GasStack asStack() {
		Gas gas = GasRegistries.GAS_REGISTRY.getOptional(ResourceLocation.parse(id))
			.orElseThrow(() -> new IllegalArgumentException("Gas ID must be registered; got '" + id + "'."));
		return new GasStack(gas, amount);
	}

	public GasRecipeRequirement asIngredient() {
		return GasRecipeRequirement.of(asStack());
	}

	static ResourceLocation modId(String path) {
		return ResourceLocation.fromNamespaceAndPath(CreateElectrolysisBasin.MODID, path);
	}
}
