package com.chemiofitor.create.electrolysisbasin.recipe;

import org.jetbrains.annotations.NotNull;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.ty.createcraftedbeginning.recipe.gas.processing.GasProcessingRecipe;

/**
 * 电解配方。
 *
 * <p>继承 CCB 的 {@link GasProcessingRecipe}：它已经处理了气体输入/输出（gas_ingredients / gas_results）
 * 的序列化与 validate()，我们只需要再加电学字段。
 *
 * <p>刻意不继承 {@code BasinRecipe}：那会把参数类型钉死成 {@code ProcessingRecipeParams}。
 * 代价是 {@code BasinRecipe.apply} 用不了，扣料与产物校验要在方块实体里自己写。
 *
 * <p>时间是电流算出来的，所以 {@link #canSpecifyDuration()} 返回 false。
 */
public class ElectrolysisRecipe extends GasProcessingRecipe<RecipeInput, ElectrolysisRecipeParams> {

	public ElectrolysisRecipe(ElectrolysisRecipeParams params) {
		super(ElectrolysisRecipeType.INFO, params);
	}

	public double voltage() {
		return params.voltage();
	}

	public double resistance() {
		return params.resistance();
	}

	public double charge() {
		return params.charge();
	}

	/** 最低工作温度（°C），低于它只通流加热、不产出。 */
	public double minTemperature() {
		return params.minTemperature();
	}

	@Override
	protected int getMaxInputCount() {
		return 4;
	}

	@Override
	protected int getMaxOutputCount() {
		return 4;
	}

	@Override
	protected int getMaxFluidInputCount() {
		return 2;
	}

	@Override
	protected int getMaxFluidOutputCount() {
		return 2;
	}

	@Override
	protected int getMaxGasInputCount() {
		return 3;
	}

	@Override
	protected int getMaxGasOutputCount() {
		return 3;
	}

	@Override
	protected boolean canRequireHeat() {
		return true;
	}

	@Override
	protected boolean canSpecifyDuration() {
		return false;
	}

	/** 和 Create 的加工配方一样，匹配交给机器的查找逻辑，这里不做。 */
	@Override
	public boolean matches(@NotNull RecipeInput input, @NotNull Level level) {
		return false;
	}

	@Override
	public java.util.List<String> validate() {
		java.util.List<String> errors = super.validate();
		if (params.resistance() <= 0)
			errors.add("Electrolysis cell resistance must be greater than zero.");
		if (params.charge() <= 0)
			errors.add("Electrolysis charge requirement must be greater than zero.");
		if (params.voltage() < 0)
			errors.add("Electrolysis decomposition voltage must not be negative.");
		if (!Double.isFinite(params.minTemperature()))
			errors.add("Electrolysis minimum temperature must be a finite number.");
		return errors;
	}

	public static class Builder<R extends ElectrolysisRecipe>
			extends ProcessingRecipeBuilder<ElectrolysisRecipeParams, R, Builder<R>> {

		public Builder(ProcessingRecipe.Factory<ElectrolysisRecipeParams, R> factory,
				net.minecraft.resources.ResourceLocation recipeId) {
			super(factory, recipeId);
		}

		@Override
		protected ElectrolysisRecipeParams createParams() {
			return new ElectrolysisRecipeParams();
		}

		@Override
		public Builder<R> self() {
			return this;
		}

		public Builder<R> voltage(double value) {
			params.voltage(value);
			return this;
		}

		public Builder<R> resistance(double value) {
			params.resistance(value);
			return this;
		}

		public Builder<R> charge(double value) {
			params.charge(value);
			return this;
		}

		public Builder<R> minTemperature(double value) {
			params.minTemperature(value);
			return this;
		}

		/** 以「电子摩尔数」写配方，内部按游戏内缩放折算成库仑。 */
		public Builder<R> electrons(double moles) {
			return charge(moles * ElectrolysisRecipeType.FARADAY_PER_MOLE);
		}
	}

	public static class Serializer<R extends ElectrolysisRecipe> implements RecipeSerializer<R> {
		private final MapCodec<R> codec;
		private final StreamCodec<RegistryFriendlyByteBuf, R> streamCodec;

		public Serializer(ProcessingRecipe.Factory<ElectrolysisRecipeParams, R> factory) {
			this.codec = ProcessingRecipe.codec(factory, ElectrolysisRecipeParams.CODEC);
			this.streamCodec = ProcessingRecipe.streamCodec(factory, ElectrolysisRecipeParams.STREAM_CODEC);
		}

		@Override
		public MapCodec<R> codec() {
			return codec;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, R> streamCodec() {
			return streamCodec;
		}
	}
}
