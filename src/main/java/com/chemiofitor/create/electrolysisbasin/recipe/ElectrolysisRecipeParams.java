package com.chemiofitor.create.electrolysisbasin.recipe;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.fluids.FluidStack;
import net.ty.createcraftedbeginning.recipe.gas.processing.GasProcessingRecipeParams;

/**
 * 电解配方的参数：机巧新生的气体字段（gas_ingredients / gas_results）+ 电解自己的三个电学字段。
 *
 * <p>CCB 的 {@code GasProcessingRecipeParams} 已经把 Create 的四个基础字段和气体字段串好了，
 * 这里只需要把它的 codec 当成 group 的第一个元素，再往后接电压/电阻/电荷——和 CCB 自己
 * 的写法（{@code gasRecipeCodec(...)}）完全同构，JSON 依然是平铺的。
 */
public class ElectrolysisRecipeParams extends GasProcessingRecipeParams {
	public static final MapCodec<ElectrolysisRecipeParams> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
			gasRecipeCodec(ElectrolysisRecipeParams::new).forGetter(Function.identity()),
			Codec.DOUBLE.optionalFieldOf("voltage", 6.0).forGetter(ElectrolysisRecipeParams::voltage),
			Codec.DOUBLE.optionalFieldOf("resistance", 3.0).forGetter(ElectrolysisRecipeParams::resistance),
			Codec.DOUBLE.optionalFieldOf("charge", 48.25).forGetter(ElectrolysisRecipeParams::charge),
			Codec.DOUBLE.optionalFieldOf("min_temperature", 0.0).forGetter(ElectrolysisRecipeParams::minTemperature),
			// 只读字段：把流体产物单独写在一个键里，解码时并入 results（Create 6 把物品和流体放在同一个数组里）。
			// 编码时返回空 Optional，避免内容和 results 重复。
			FluidStack.CODEC.listOf().optionalFieldOf("fluid_results")
				.forGetter(params -> Optional.<List<FluidStack>>empty())
	).apply(instance, (params, voltage, resistance, charge, minTemperature, fluidResults) -> {
		params.voltage = voltage;
		params.resistance = resistance;
		params.charge = charge;
		params.minTemperature = minTemperature;
		fluidResults.ifPresent(params.fluidResults::addAll);
		return params;
	}));

	public static final StreamCodec<RegistryFriendlyByteBuf, ElectrolysisRecipeParams> STREAM_CODEC =
			streamCodec(ElectrolysisRecipeParams::new);

	/** 分解电压 E0，单位 V。 */
	protected double voltage = 6.0;
	/** 槽电阻 R，单位 Ω。 */
	protected double resistance = 3.0;
	/** 每批次所需电荷，单位 C。 */
	protected double charge = 48.25;
	/** 最低工作温度，单位 °C；低于它只加热不产出。 */
	protected double minTemperature = 0.0;

	public double voltage() {
		return voltage;
	}

	public double resistance() {
		return resistance;
	}

	public double charge() {
		return charge;
	}

	public double minTemperature() {
		return minTemperature;
	}

	public ElectrolysisRecipeParams voltage(double voltage) {
		this.voltage = voltage;
		return this;
	}

	public ElectrolysisRecipeParams resistance(double resistance) {
		this.resistance = resistance;
		return this;
	}

	public ElectrolysisRecipeParams charge(double charge) {
		this.charge = charge;
		return this;
	}

	public ElectrolysisRecipeParams minTemperature(double minTemperature) {
		this.minTemperature = minTemperature;
		return this;
	}

	@Override
	protected void encode(RegistryFriendlyByteBuf buffer) {
		super.encode(buffer);
		ByteBufCodecs.DOUBLE.encode(buffer, voltage);
		ByteBufCodecs.DOUBLE.encode(buffer, resistance);
		ByteBufCodecs.DOUBLE.encode(buffer, charge);
		ByteBufCodecs.DOUBLE.encode(buffer, minTemperature);
	}

	@Override
	protected void decode(RegistryFriendlyByteBuf buffer) {
		super.decode(buffer);
		voltage = ByteBufCodecs.DOUBLE.decode(buffer);
		resistance = ByteBufCodecs.DOUBLE.decode(buffer);
		charge = ByteBufCodecs.DOUBLE.decode(buffer);
		minTemperature = ByteBufCodecs.DOUBLE.decode(buffer);
	}
}
