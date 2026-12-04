package com.chemiofitor.create.electrolysisbasin.content.basin;

import org.patryk3211.powergrid.electricity.sim.AbstractElectricWire;
import org.patryk3211.powergrid.electricity.sim.ElectricalNetwork;
import org.patryk3211.powergrid.electricity.sim.node.IElectricNode;
import org.patryk3211.powergrid.electricity.sim.solver.IResidualAdder;
import org.patryk3211.powergrid.electricity.sim.solver.ISolverHook;

/**
 * 电解槽的电学模型：带分解电压的非线性电阻。
 *
 * <pre>
 *   I(U) = 0                        (|U| &lt;= E0)   没到分解电压，不反应
 *   I(U) = (U - sign(U)·E0) / R     (|U| &gt;  E0)   过压部分才产生电流
 * </pre>
 *
 * 曲线是**奇对称**的：反接一样电解，只是阴阳极互换；单槽只有一个产出方向，
 * 所以产物与极性无关，只要电压到位、方向无所谓。
 *
 * 在每个牛顿迭代里线性化成「电导 G + 等效电流源 Ieq」：
 * G = 1/R，Ieq = -sign(U)·E0/R。低于阈值时 G = G_MIN，等于断路。
 * 极性由节点顺序决定：电流为正表示 node1 -> node2。
 */
public class ElectrolysisWire extends AbstractElectricWire implements ISolverHook {
	private float decompositionVoltage = 6f;
	private float resistance = 3f;
	/** 无电解液、产物放不下、极化时置 false，等价于断路。 */
	private boolean active = true;

	private double conductance = ElectricalNetwork.G_MIN;
	private double currentSource = 0;

	public ElectrolysisWire(IElectricNode positive, IElectricNode negative) {
		super(positive, negative);
	}

	public void setCell(float decompositionVoltage, float resistance, boolean active) {
		this.decompositionVoltage = decompositionVoltage;
		this.resistance = resistance;
		this.active = active;
	}

	public void setActive(boolean active) {
		this.active = active;
	}

	public float decompositionVoltage() {
		return decompositionVoltage;
	}

	public float resistance() {
		return resistance;
	}

	@Override
	public void startIteration(int iteration) {
		double voltage = potentialDifference();
		double magnitude = Math.abs(voltage);

		double nextConductance;
		double nextCurrent;
		if (active && magnitude > decompositionVoltage) {
			nextConductance = 1.0 / resistance;
			// 反接时 E0 跟着换向，曲线始终是奇对称的
			nextCurrent = (voltage - Math.copySign(decompositionVoltage, voltage)) / resistance;
		} else {
			nextConductance = ElectricalNetwork.G_MIN;
			nextCurrent = 0;
		}

		if (network != null && nextConductance != conductance)
			network.updateConductance(this, nextConductance - conductance);

		conductance = nextConductance;
		currentSource = nextCurrent - conductance * voltage;
	}

	@Override
	public void addResidual(IResidualAdder residual) {
		residual.add(node1.getIndex(), currentSource);
		residual.add(node2.getIndex(), -currentSource);
	}

	@Override
	public double conductance() {
		return conductance;
	}

	@Override
	public double current() {
		return currentSource + conductance * potentialDifference();
	}

	@Override
	public String toString() {
		return String.format("ElectrolysisWire(E0=%g, R=%g)", decompositionVoltage, resistance);
	}
}
