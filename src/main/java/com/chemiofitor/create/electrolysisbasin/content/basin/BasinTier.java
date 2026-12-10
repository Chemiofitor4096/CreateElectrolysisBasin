package com.chemiofitor.create.electrolysisbasin.content.basin;

import com.chemiofitor.create.electrolysisbasin.EBConfig;

/**
 * 两种机器的静态参数。热学和产量参数在 {@link EBConfig} 里可调。
 */
public enum BasinTier {
	/** 标准电解盆：自带两个接线柱，常温工艺。 */
	STANDARD("electrolysis_basin", true, 1000, 1000, 250.0f, 3.0f, 0.55f),
	/** 耐热电解盆：没有接线柱，用设备接线器接电，可上熔盐之类的高温工艺。 */
	REFRACTORY("refractory_electrolysis_basin", false, 1000, 1000, 800.0f, 10.0f, 0.30f);

	private final String id;
	private final boolean terminals;
	private final int fluidTankCapacity;
	private final long gasTankVolume;
	private final float defaultOverheat;
	private final float defaultThermalMass;
	private final float defaultDissipation;

	BasinTier(String id, boolean terminals, int fluidTankCapacity, long gasTankVolume,
			  float defaultOverheat, float defaultThermalMass, float defaultDissipation) {
		this.id = id;
		this.terminals = terminals;
		this.fluidTankCapacity = fluidTankCapacity;
		this.gasTankVolume = gasTankVolume;
		this.defaultOverheat = defaultOverheat;
		this.defaultThermalMass = defaultThermalMass;
		this.defaultDissipation = defaultDissipation;
	}

	public String id() {
		return id;
	}

	public boolean hasTerminals() {
		return terminals;
	}

	public int fluidTankCapacity() {
		return fluidTankCapacity;
	}

	public long gasTankVolume() {
		return gasTankVolume;
	}

	public float defaultOverheat() {
		return defaultOverheat;
	}

	public float defaultThermalMass() {
		return defaultThermalMass;
	}

	public float defaultDissipation() {
		return defaultDissipation;
	}

	public EBConfig.MachineSettings settings() {
		return this == REFRACTORY ? EBConfig.REFRACTORY : EBConfig.STANDARD;
	}
}
