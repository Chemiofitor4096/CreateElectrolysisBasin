package com.chemiofitor.create.electrolysisbasin.recipe;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 电解配方类型。
 *
 * <p>Create 自己的 {@code AllRecipeTypes} 内部注册器是 private，附属模组的常规写法是
 * 自己实现 {@link IRecipeTypeInfo}，再用一对 DeferredRegister 注册序列化器与类型。
 */
public final class ElectrolysisRecipeType implements IRecipeTypeInfo {
	public static final ResourceLocation ID =
		ResourceLocation.fromNamespaceAndPath(CreateElectrolysisBasin.MODID, "electrolysis");

	/** 游戏内缩放后的法拉第常数：1 mol 电子 = 96.485 C（现实值的 1/1000）。 */
	public static final double FARADAY_PER_MOLE = 96.485;

	private static final DeferredRegister<RecipeType<?>> TYPES =
		DeferredRegister.create(Registries.RECIPE_TYPE, CreateElectrolysisBasin.MODID);
	private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
		DeferredRegister.create(BuiltInRegistries.RECIPE_SERIALIZER, CreateElectrolysisBasin.MODID);

	public static final DeferredHolder<RecipeType<?>, RecipeType<ElectrolysisRecipe>> TYPE =
		TYPES.register("electrolysis", () -> new RecipeType<>() {
			@Override
			public String toString() {
				return ID.toString();
			}
		});

	public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ElectrolysisRecipe>> SERIALIZER =
		SERIALIZERS.register("electrolysis", () -> new ElectrolysisRecipe.Serializer<>(ElectrolysisRecipe::new));

	public static final ElectrolysisRecipeType INFO = new ElectrolysisRecipeType();

	private ElectrolysisRecipeType() {
	}

	public static void register(IEventBus modEventBus) {
		TYPES.register(modEventBus);
		SERIALIZERS.register(modEventBus);
	}

	@Override
	public ResourceLocation getId() {
		return ID;
	}

	@SuppressWarnings("unchecked")
	@Override
	public <T extends RecipeSerializer<?>> T getSerializer() {
		return (T) SERIALIZER.get();
	}

	@SuppressWarnings("unchecked")
	@Override
	public <I extends RecipeInput, R extends Recipe<I>> RecipeType<R> getType() {
		return (RecipeType<R>) TYPE.get();
	}
}
