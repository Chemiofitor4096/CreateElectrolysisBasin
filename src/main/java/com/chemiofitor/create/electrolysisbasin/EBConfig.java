package com.chemiofitor.create.electrolysisbasin;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * 服务端配置。每台机器一组参数，整合包作者可以分别调。
 *
 * <p>热学公式（交错电网 {@code ThermalBehaviour}）：
 * <ul>
 *   <li>平衡温度 = 环境温度 + 功率 / {@code dissipationFactor}</li>
 *   <li>不过热的极限功率 = (过热点 − 环境温度) × {@code dissipationFactor}</li>
 *   <li>{@code thermalMass} 只影响升降温速度，不影响平衡温度</li>
 * </ul>
 */
public final class EBConfig {
	public static final ModConfigSpec SPEC;

	public static final ModConfigSpec.DoubleValue BLAZE_KINDLED_WATTS;
	public static final ModConfigSpec.DoubleValue BLAZE_SEETHING_WATTS;
	public static final ModConfigSpec.BooleanValue CONTINUOUS_OUTPUT;
	public static final ModConfigSpec.DoubleValue COOLING_SOURCE_WATTS;
	public static final ModConfigSpec.DoubleValue MIN_TEMPERATURE;

	public static final MachineSettings STANDARD;
	public static final MachineSettings REFRACTORY;

	public record MachineSettings(ModConfigSpec.DoubleValue overheatTemperature,
								  ModConfigSpec.DoubleValue thermalMass,
								  ModConfigSpec.DoubleValue dissipationFactor,
								  ModConfigSpec.DoubleValue outputScale) {
	}

	static {
		ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

		builder.comment("External heat and production behaviour.").push("heat");
		BLAZE_KINDLED_WATTS = builder
			.comment("Watts injected by a kindled blaze burner placed under the basin.")
			.defineInRange("blazeBurnerKindledWatts", 50.0, 0.0, 10000.0);
		BLAZE_SEETHING_WATTS = builder
			.comment("Watts injected by a seething blaze burner placed under the basin.")
			.defineInRange("blazeBurnerSeethingWatts", 120.0, 0.0, 10000.0);
		CONTINUOUS_OUTPUT = builder
			.comment("Produce continuously every tick instead of in whole batches.")
			.define("continuousOutput", true);
		COOLING_SOURCE_WATTS = builder
			.comment("Watts removed by a cooling source directly under the basin (a chilled Breeze Cooler).",
				"Applied as negative power, so the basin can go below ambient.")
			.defineInRange("coolingSourceWatts", 120.0, 0.0, 10000.0);
		MIN_TEMPERATURE = builder
			.comment("Lowest temperature (C) a cooling source can pull the basin down to.",
				"Must stay above absolute zero (-273); the cooler throttles as it approaches this floor.")
			.defineInRange("minTemperature", -100.0, -273.0, 10000.0);
		builder.pop();

		STANDARD = machine(builder, "electrolysis_basin", 250.0, 3.0, 0.55);
		REFRACTORY = machine(builder, "refractory_electrolysis_basin", 800.0, 10.0, 0.30);

		SPEC = builder.build();
	}

	private static MachineSettings machine(ModConfigSpec.Builder builder, String id, double overheat,
										   double thermalMass, double dissipation) {
		builder.comment("Parameters for " + id + ".").push(id);
		MachineSettings settings = new MachineSettings(
			builder.comment("Temperature (C) at which the basin overheats and explodes.")
				.defineInRange("overheatTemperature", overheat, 1.0, 20000.0),
			builder.comment("Thermal mass: higher values heat up and cool down more slowly.")
				.defineInRange("thermalMass", thermalMass, 0.1, 1000.0),
			builder.comment("Dissipation factor: equilibrium temperature = ambient + power / factor.")
				.defineInRange("dissipationFactor", dissipation, 0.001, 100.0),
			builder.comment("Multiplier applied to production speed.")
				.defineInRange("outputScale", 1.0, 0.0, 100.0));
		builder.pop();
		return settings;
	}

	private EBConfig() {
	}
}
