package com.chemiofitor.create.electrolysisbasin.content.basin;

import java.util.List;

import com.chemiofitor.create.electrolysisbasin.index.EBLang;
import com.chemiofitor.create.electrolysisbasin.index.EBTags;
import com.chemiofitor.create.electrolysisbasin.recipe.ElectrolysisRecipe;
import com.chemiofitor.create.electrolysisbasin.recipe.ElectrolysisRecipeType;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.fluid.CombinedTankWrapper;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.foundation.item.SmartInventory;
import com.simibubi.create.foundation.utility.CreateLang;

import net.createmod.catnip.lang.LangBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import net.neoforged.neoforge.items.wrapper.CombinedInvWrapper;

import net.ty.createcraftedbeginning.api.gas.GasAction;
import net.ty.createcraftedbeginning.api.gas.GasPressure;
import net.ty.createcraftedbeginning.api.gas.GasStack;
import net.ty.createcraftedbeginning.api.gas.handler.GasHandler;
import net.ty.createcraftedbeginning.api.gas.handler.GasStorageHandler;
import net.ty.createcraftedbeginning.api.gasreleasehandlers.GasReleaseCause;
import net.ty.createcraftedbeginning.gas.behaviour.SmartGasTankBehaviour;
import net.ty.createcraftedbeginning.gas.release.GasReleaseRequest;
import net.ty.createcraftedbeginning.gas.release.GasReleaseService;
import net.ty.createcraftedbeginning.gas.storage.handler.CombinedGasStorageHandler;
import net.ty.createcraftedbeginning.gas.visual.GasUnitFormat;
import net.ty.createcraftedbeginning.recipe.gas.ingredient.SizedGasIngredient;

import org.patryk3211.powergrid.electricity.base.ElectricBlockEntity;
import org.patryk3211.powergrid.electricity.base.IElectricEntity;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;

/**
 * 电解工作盆的方块实体。
 *
 * <p>容器部分照 Create 的 Basin：9 格输入 + 9 格输出、2×1000 mB 输入罐 + 2×1000 mB 输出罐，
 * 另外加 CCB 的气体：1×1000 GU 输入罐 + 2×1000 GU 输出罐。
 *
 * <p>电学部分：两个电路节点之间挂一条 {@link ElectrolysisWire}，它的分解电压/电阻每 tick
 * 从当前配方同步。电荷按 {@code Q += |I| × 0.05} 累积，攒够配方要求的库仑数就出一批产物。
 */
public class ElectrolysisBasinBlockEntity extends ElectricBlockEntity implements IHaveGoggleInformation {
	public static final int INPUT_SLOTS = 9;
	public static final int OUTPUT_SLOTS = 9;
	public static final int TANK_CAPACITY = 1000;
	/** 每格气罐的体积（L，1 atm 下 1 L = 1 GU）。和机巧新生的机器同一量级：注入室 10 kL、反应釜 90 kL。 */
	public static final long GAS_TANK_VOLUME = 1000;

	/** 一次电路求解 tick = 0.05 秒。 */
	private static final double TICK_SECONDS = 0.05;

	public SmartInventory inputInventory;
	public SmartInventory outputInventory;
	public SmartFluidTankBehaviour inputTank;
	public SmartFluidTankBehaviour outputTank;
	public SmartGasTankBehaviour inputGasTank;
	public SmartGasTankBehaviour outputGasTank;

	public IItemHandlerModifiable itemCapability;
	public IFluidHandler fluidCapability;
	public GasStorageHandler gasCapability;

	private ElectrolysisWire cell;
	private ElectrolysisRecipe currentRecipe;
	private double accumulatedCharge;
	private int recipeCooldown;
	private int syncCooldown;
	private int leakCooldown;
	private boolean outputBlocked;

	private float displayVoltage;
	private float displayCurrent;
	private float displayPower;
	private float displayTemperature;

	// 护目镜在客户端渲染，配方信息必须单独同步过去（Recipe 对象本身不能过网络）
	private boolean displayHasRecipe;
	private boolean displayVenting;
	private float displayRecipeVoltage;
	private float displayRecipeResistance;
	private double displayRecipeCharge;

	public ElectrolysisBasinBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		inputInventory = new SmartInventory(INPUT_SLOTS, this, 64, false);
		outputInventory = new SmartInventory(OUTPUT_SLOTS, this, 64, false).forbidInsertion();
		itemCapability = new CombinedInvWrapper(inputInventory, outputInventory);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours); // 电学 + 热学；buildCircuit 在 super 里被调用

		inputTank = new SmartFluidTankBehaviour(SmartFluidTankBehaviour.INPUT, this, 2, TANK_CAPACITY, true)
			.whenFluidUpdates(this::notifyContentsChanged);
		outputTank = new SmartFluidTankBehaviour(SmartFluidTankBehaviour.OUTPUT, this, 2, TANK_CAPACITY, true)
			.whenFluidUpdates(this::notifyContentsChanged)
			.forbidInsertion();
		behaviours.add(inputTank);
		behaviours.add(outputTank);

		inputGasTank = new SmartGasTankBehaviour(SmartGasTankBehaviour.INPUT, this, 3, GAS_TANK_VOLUME,
				GasPressure.REFERENCE_PRESSURE_PA, true)
			.whenTankUpdates(this::notifyContentsChanged);
		outputGasTank = new SmartGasTankBehaviour(SmartGasTankBehaviour.OUTPUT, this, 3, GAS_TANK_VOLUME,
				GasPressure.REFERENCE_PRESSURE_PA, true)
			.whenTankUpdates(this::notifyContentsChanged)
			.forbidInsertion();
		behaviours.add(inputGasTank);
		behaviours.add(outputGasTank);

		fluidCapability = new CombinedTankWrapper(outputTank.getCapability(), inputTank.getCapability());
		gasCapability = new CombinedGasStorageHandler(outputGasTank.getCapability(), inputGasTank.getCapability());
	}

	@Override
	public void buildCircuit(IElectricEntity.CircuitBuilder builder) {
		builder.setTerminalCount(2);
		cell = new ElectrolysisWire(builder.terminalNode(0), builder.terminalNode(1));
		builder.add(cell);
	}

	@Override
	public ThermalBehaviour specifyThermalBehaviour() {
		// 额定约 80 W，180 °C 爆炸
		return ThermalBehaviour.always(this, 3.0f, 0.6f, 180f);
	}

	@Override
	public void electricalTick() {
		if (cell == null)
			return;
		applyPower(cell);
		displayVoltage = (float) cell.potentialDifference();
		displayCurrent = (float) cell.current();
		displayPower = (float) cell.power();
	}

	@Override
	public void tick() {
		super.tick(); // 内部先跑 electricalTick()
		if (level == null)
			return;

		if (level.isClientSide) {
			spawnBubbles();
			return;
		}

		// 敞口：罐里存不住气，存量也持续放掉
		if (canVent())
			leakOutputGas();

		if (--recipeCooldown <= 0) {
			recipeCooldown = 10;
			refreshRecipe();
		}

		boolean active = currentRecipe != null && !outputBlocked && cell != null;
		if (cell != null) {
			cell.setCell(currentRecipe == null ? 0f : (float) currentRecipe.voltage(),
					currentRecipe == null ? 1f : (float) currentRecipe.resistance(), active);
		}
		if (thermalBehaviour != null)
			displayTemperature = thermalBehaviour.getTemperature();

		if (!active) {
			accumulatedCharge = Math.max(0, accumulatedCharge - 0.02);
			if (++syncCooldown >= 20) {
				syncCooldown = 0;
				sendData();
			}
			return;
		}

		double amps = Math.abs(cell.current());
		accumulatedCharge += amps * TICK_SECONDS;

		if (accumulatedCharge >= currentRecipe.charge()) {
			if (tryProcess(currentRecipe)) {
				accumulatedCharge = Math.max(0, accumulatedCharge - currentRecipe.charge());
				setChanged();
				sendData();
			} else {
				outputBlocked = true;
				accumulatedCharge = currentRecipe.charge();
			}
		}

		if (++syncCooldown >= 10) {
			syncCooldown = 0;
			sendData();
		}
	}

	/** 敞口时罐里存不住气：每 10 tick 把输出罐里的存量也排掉，避免出现"只有某一格不漏"的错觉。 */
	private void leakOutputGas() {
		if (--leakCooldown > 0)
			return;
		leakCooldown = 10;
		GasHandler handler = outputGasTank.getCapability();
		for (int i = 0; i < handler.getTanks(); i++) {
			GasStack stack = handler.getGasInTank(i);
			if (stack.isEmpty())
				continue;
			GasStack drained = handler.drain(stack.copy(), GasAction.EXECUTE);
			if (!drained.isEmpty())
				ventGas(drained.getGasHolder(), drained.getAmount());
		}
	}

	// ---- 配方 ----

	private void refreshRecipe() {
		ElectrolysisRecipe previous = currentRecipe;
		ElectrolysisRecipe best = null;

		for (RecipeHolder<ElectrolysisRecipe> holder : level.getRecipeManager()
			.getAllRecipesFor(ElectrolysisRecipeType.TYPE.get())) {
			ElectrolysisRecipe recipe = holder.value();
			if (!matchesInputs(recipe))
				continue;
			// 电压窗口：在能驱动的前提下取分解电压最高的那条
			if (best == null || recipe.voltage() > best.voltage())
				best = recipe;
		}

		currentRecipe = best;
		outputBlocked = best != null && !canAcceptOutputs(best);
		if (best != previous)
			accumulatedCharge = 0;

		displayHasRecipe = best != null;
		// 只有真的在通流、且在产出气体时才提示逸散
		displayVenting = best != null && !best.getGasResults().isEmpty() && canVent()
			&& !outputBlocked && Math.abs(displayCurrent) > 0.01f;
		if (best != null) {
			displayRecipeVoltage = (float) best.voltage();
			displayRecipeResistance = (float) best.resistance();
			displayRecipeCharge = best.charge();
		} else {
			displayRecipeVoltage = 0;
			displayRecipeResistance = 0;
			displayRecipeCharge = 0;
		}
	}

	private boolean matchesInputs(ElectrolysisRecipe recipe) {
		if (!recipe.getRequiredHeat()
			.testBlazeBurner(getHeatLevel()))
			return false;

		int[] used = new int[inputInventory.getSlots()];
		for (Ingredient ingredient : recipe.getIngredients()) {
			boolean found = false;
			for (int slot = 0; slot < inputInventory.getSlots(); slot++) {
				var stack = inputInventory.getStackInSlot(slot);
				if (stack.getCount() <= used[slot] || !ingredient.test(stack))
					continue;
				used[slot]++;
				found = true;
				break;
			}
			if (!found)
				return false;
		}

		for (SizedFluidIngredient ingredient : recipe.getFluidIngredients())
			if (countFluid(ingredient) < ingredient.amount())
				return false;

		for (SizedGasIngredient ingredient : recipe.getGasIngredients())
			if (countGas(ingredient) < ingredient.amount())
				return false;

		return true;
	}

	private int countFluid(SizedFluidIngredient ingredient) {
		IFluidHandler handler = inputTank.getCapability();
		int total = 0;
		for (int i = 0; i < handler.getTanks(); i++) {
			FluidStack stack = handler.getFluidInTank(i);
			if (!stack.isEmpty() && ingredient.test(stack))
				total += stack.getAmount();
		}
		return total;
	}

	private long countGas(SizedGasIngredient ingredient) {
		GasHandler handler = inputGasTank.getCapability();
		long total = 0;
		for (int i = 0; i < handler.getTanks(); i++) {
			GasStack stack = handler.getGasInTank(i);
			if (!stack.isEmpty() && ingredient.test(stack))
				total += stack.getAmount();
		}
		return total;
	}

	public BlazeBurnerBlock.HeatLevel getHeatLevel() {
		if (level == null)
			return BlazeBurnerBlock.HeatLevel.NONE;
		return BasinBlockEntity.getHeatLevelOf(level.getBlockState(worldPosition.below()));
	}

	private boolean canAcceptOutputs(ElectrolysisRecipe recipe) {
		outputInventory.allowInsertion();
		outputTank.allowInsertion();
		outputGasTank.allowInsertion();
		try {
			for (ProcessingOutput output : recipe.getRollableResults()) {
				ItemStack stack = output.getStack();
				if (stack.isEmpty())
					continue;
				if (!ItemHandlerHelper.insertItemStacked(outputInventory, stack.copy(), true)
					.isEmpty())
					return false;
			}

			IFluidHandler fluids = outputTank.getCapability();
			for (FluidStack stack : recipe.getFluidResults()) {
				if (stack.isEmpty())
					continue;
				if (fluids.fill(stack.copy(), IFluidHandler.FluidAction.SIMULATE) != stack.getAmount())
					return false;
			}

			GasHandler gases = outputGasTank.getCapability();
			for (GasStack stack : recipe.getGasResults()) {
				if (stack.isEmpty())
					continue;
				// 敞口时气体直接逸散，不进罐；封口才需要罐里放得下
				if (!canVent() && gases.fill(stack.copy(), GasAction.SIMULATE) < stack.getAmount())
					return false;
			}

			return true;
		} finally {
			outputInventory.forbidInsertion();
			outputTank.forbidInsertion();
			outputGasTank.forbidInsertion();
		}
	}

	/**
	 * 盆口敞着的时候，产出的气体直接逸散到空气里。
	 * "封口" = 上方是满碰撞箱方块，或者方块在 {@code electrolysisbasin:gas_seals} 标签里
	 * （气密泵、气密管道这类碰撞箱不满但气密的设备）。
	 */
	public boolean canVent() {
		if (level == null)
			return false;
		BlockPos above = worldPosition.above();
		BlockState state = level.getBlockState(above);
		if (state.is(EBTags.GAS_SEALS))
			return false;
		return !state.isCollisionShapeFullBlock(level, above);
	}

	/** 用机巧新生的气体释放管线排掉多余气体（带它自己的音效/轮廓反馈）。 */
	private void ventGas(Holder<net.ty.createcraftedbeginning.api.gas.Gas> gas, long amount) {
		if (amount <= 0 || !(level instanceof ServerLevel serverLevel))
			return;
		GasReleaseService.release(serverLevel, GasReleaseRequest.radial(new GasStack(gas, amount),
			worldPosition.above(), GasReleaseCause.OVERFLOW));
	}

	private boolean tryProcess(ElectrolysisRecipe recipe) {
		if (!canAcceptOutputs(recipe))
			return false;

		for (Ingredient ingredient : recipe.getIngredients())
			if (!extractItem(ingredient))
				return false;
		for (SizedFluidIngredient ingredient : recipe.getFluidIngredients())
			drainFluid(ingredient, ingredient.amount());
		for (SizedGasIngredient ingredient : recipe.getGasIngredients())
			drainGas(ingredient, ingredient.amount());

		outputInventory.allowInsertion();
		outputTank.allowInsertion();
		outputGasTank.allowInsertion();
		try {
			for (ItemStack stack : recipe.rollResults(level.random))
				ItemHandlerHelper.insertItemStacked(outputInventory, stack, false);

			IFluidHandler fluids = outputTank.getCapability();
			for (FluidStack stack : recipe.getFluidResults())
				if (!stack.isEmpty())
					fluids.fill(stack.copy(), IFluidHandler.FluidAction.EXECUTE);

			GasHandler gases = outputGasTank.getCapability();
			boolean venting = canVent();
			for (GasStack stack : recipe.getGasResults()) {
				if (stack.isEmpty())
					continue;
				if (venting) {
					// 开着口：产出的气体直接排到空气里，罐子留不住
					ventGas(stack.getGasHolder(), stack.getAmount());
				} else {
					// 封了口：进罐；万一没吃下（理论上 canAcceptOutputs 已经保证），剩下的也排掉免得丢气
					long filled = gases.fill(stack.copy(), GasAction.EXECUTE);
					long leftover = stack.getAmount() - filled;
					if (leftover > 0)
						ventGas(stack.getGasHolder(), leftover);
				}
			}
		} finally {
			outputInventory.forbidInsertion();
			outputTank.forbidInsertion();
			outputGasTank.forbidInsertion();
		}

		return true;
	}

	private boolean extractItem(Ingredient ingredient) {
		for (int slot = 0; slot < inputInventory.getSlots(); slot++) {
			ItemStack stack = inputInventory.getStackInSlot(slot);
			if (stack.isEmpty() || !ingredient.test(stack))
				continue;
			inputInventory.extractItem(slot, 1, false);
			return true;
		}
		return false;
	}

	private void drainFluid(SizedFluidIngredient ingredient, int amount) {
		IFluidHandler handler = inputTank.getCapability();
		int remaining = amount;
		for (int i = 0; i < handler.getTanks() && remaining > 0; i++) {
			FluidStack stack = handler.getFluidInTank(i);
			if (stack.isEmpty() || !ingredient.test(stack))
				continue;
			FluidStack drained = handler.drain(
				new FluidStack(stack.getFluid(), Math.min(remaining, stack.getAmount())),
				IFluidHandler.FluidAction.EXECUTE);
			remaining -= drained.getAmount();
		}
	}

	private void drainGas(SizedGasIngredient ingredient, long amount) {
		GasHandler handler = inputGasTank.getCapability();
		long remaining = amount;
		for (int i = 0; i < handler.getTanks() && remaining > 0; i++) {
			GasStack stack = handler.getGasInTank(i);
			if (stack.isEmpty() || !ingredient.test(stack))
				continue;
			GasStack drained = handler.drain(
				new GasStack(stack.getGasHolder(), Math.min(remaining, stack.getAmount())), GasAction.EXECUTE);
			remaining -= drained.getAmount();
		}
	}

	private void notifyContentsChanged() {
		setChanged();
	}

	/**
	 * 反应时的气泡：只在客户端跑，电流和液面都是同步下来的值。
	 * 有电流 + 电解液时，从液面上冒一点气泡。
	 */
	public void spawnBubbles() {
		if (Math.abs(displayCurrent) < 0.01f)
			return;
		if (inputTank == null || inputTank.isEmpty())
			return;
		if (level.random.nextFloat() > 0.35f)
			return;

		float units = getTotalFluidUnits(0);
		if (units < 1)
			return;

		float fill = Mth.clamp(units / 2000f, 0f, 1f);
		float level01 = 1 - (1 - fill) * (1 - fill);
		double surface = worldPosition.getY() + 2 / 16.0 + 12 / 16.0 * level01 + 1 / 32.0;

		double x = worldPosition.getX() + 0.25 + level.random.nextDouble() * 0.5;
		double z = worldPosition.getZ() + 0.25 + level.random.nextDouble() * 0.5;
		level.addParticle(ParticleTypes.BUBBLE_POP, x, surface, z, 0, 0.02, 0);
	}

	// ---- 只读访问（护目镜/渲染/JEI 以后要用） ----

	/** 输入罐 + 输出罐里的液体总量，供液面渲染用（和 Basin 的算法一致）。 */
	public float getTotalFluidUnits(float partialTicks) {
		float totalUnits = 0;
		for (SmartFluidTankBehaviour behaviour : new SmartFluidTankBehaviour[] { inputTank, outputTank }) {
			if (behaviour == null)
				continue;
			for (SmartFluidTankBehaviour.TankSegment tankSegment : behaviour.getTanks()) {
				if (tankSegment.getRenderedFluid()
					.isEmpty())
					continue;
				float units = tankSegment.getTotalUnits(partialTicks);
				if (units < 1)
					continue;
				totalUnits += units;
			}
		}
		return totalUnits;
	}

	public ElectrolysisRecipe getCurrentRecipe() {
		return currentRecipe;
	}

	public double getAccumulatedCharge() {
		return accumulatedCharge;
	}

	public float getDisplayVoltage() {
		return displayVoltage;
	}

	public float getDisplayCurrent() {
		return displayCurrent;
	}

	public boolean isOutputBlocked() {
		return outputBlocked;
	}

	// ---- 存档 / 同步 ----

	@Override
	protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		super.read(compound, registries, clientPacket);
		inputInventory.deserializeNBT(registries, compound.getCompound("InputItems"));
		outputInventory.deserializeNBT(registries, compound.getCompound("OutputItems"));
		accumulatedCharge = compound.getDouble("Charge");
		displayVoltage = compound.getFloat("Voltage");
		displayCurrent = compound.getFloat("Current");
		displayPower = compound.getFloat("Power");
		displayTemperature = compound.getFloat("Temperature");
		displayHasRecipe = compound.getBoolean("HasRecipe");
		displayVenting = compound.getBoolean("Venting");
		displayRecipeVoltage = compound.getFloat("RecipeVoltage");
		displayRecipeResistance = compound.getFloat("RecipeResistance");
		displayRecipeCharge = compound.getDouble("RecipeCharge");
	}

	@Override
	public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(compound, registries, clientPacket);
		compound.put("InputItems", inputInventory.serializeNBT(registries));
		compound.put("OutputItems", outputInventory.serializeNBT(registries));
		compound.putDouble("Charge", accumulatedCharge);
		// 护目镜在客户端读，所以仪表数值也同步过去
		compound.putFloat("Voltage", displayVoltage);
		compound.putFloat("Current", displayCurrent);
		compound.putFloat("Power", displayPower);
		compound.putFloat("Temperature", displayTemperature);
		compound.putBoolean("HasRecipe", displayHasRecipe);
		compound.putBoolean("Venting", displayVenting);
		compound.putFloat("RecipeVoltage", displayRecipeVoltage);
		compound.putFloat("RecipeResistance", displayRecipeResistance);
		compound.putDouble("RecipeCharge", displayRecipeCharge);
	}

	@Override
	public void destroy() {
		super.destroy();
		ItemHelper.dropContents(level, worldPosition, inputInventory);
		ItemHelper.dropContents(level, worldPosition, outputInventory);
	}

	// ---- 护目镜 ----
	//
	// 排版只有三条规则（和 Create 的 Basin 一致）：
	//   1. 分组标题：indent 0，以「：」结尾，后面没有值；
	//   2. 分组内容：indent 1，`名称 值 单位`，空格分隔，不写冒号，不换行；
	//   3. 状态提示：indent 1 单独一行，不跟值（逸散 / 堵塞 / 没有电解液）。
	//
	// 电压、电流、功率、温度不在这里显示：交错电网有电压表/电流表/温度计，
	// 这些量应该让玩家用仪表去测，而不是白送在 tooltip 上。

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		EBLang.translate("gui.header")
			.forGoggles(tooltip);

		// 状态行：只在有情况时出现
		if (!displayHasRecipe)
			EBLang.translate("gui.no_recipe")
				.style(ChatFormatting.DARK_GRAY)
				.forGoggles(tooltip, 1);
		if (displayVenting)
			EBLang.translate("gui.venting")
				.style(ChatFormatting.AQUA)
				.forGoggles(tooltip, 1);
		if (displayHasRecipe && outputBlocked)
			EBLang.translate("gui.blocked")
				.style(ChatFormatting.RED)
				.forGoggles(tooltip, 1);

		// 电解槽参数：分组标题 + 两行数值
		if (displayHasRecipe) {
			EBLang.translate("gui.cell")
				.forGoggles(tooltip);
			EBLang.translate("gui.cell.voltage", fmt(displayRecipeVoltage))
				.style(ChatFormatting.AQUA)
				.forGoggles(tooltip, 1);
			EBLang.translate("gui.cell.resistance", fmt(displayRecipeResistance))
				.style(ChatFormatting.AQUA)
				.forGoggles(tooltip, 1);
		}

		addContentsTooltip(tooltip);

		return true;
	}

	/** 内容物：物品、流体、气体各占一行，格式见上面的排版约定。 */
	private void addContentsTooltip(List<Component> tooltip) {
		int headerIndex = tooltip.size();
		EBLang.translate("gui.contents")
			.forGoggles(tooltip);
		boolean empty = true;

		if (itemCapability != null) {
			for (int i = 0; i < itemCapability.getSlots(); i++) {
				ItemStack stack = itemCapability.getStackInSlot(i);
				if (stack.isEmpty())
					continue;
				EBLang.text("")
					.add(Component.translatable(stack.getDescriptionId())
						.withStyle(ChatFormatting.GRAY))
					.add(EBLang.text(" x" + stack.getCount())
						.style(ChatFormatting.GREEN))
					.forGoggles(tooltip, 1);
				empty = false;
			}
		}

		LangBuilder millibuckets = CreateLang.translate("generic.unit.millibuckets");
		if (fluidCapability != null) {
			for (int i = 0; i < fluidCapability.getTanks(); i++) {
				FluidStack stack = fluidCapability.getFluidInTank(i);
				if (stack.isEmpty())
					continue;
				EBLang.text("")
					.add(CreateLang.fluidName(stack)
						.add(CreateLang.text(" "))
						.style(ChatFormatting.GRAY)
						.add(CreateLang.number(stack.getAmount())
							.add(millibuckets)
							.style(ChatFormatting.BLUE)))
					.forGoggles(tooltip, 1);
				empty = false;
			}
		}

		if (gasCapability != null) {
			for (int i = 0; i < gasCapability.getTanks(); i++) {
				GasStack stack = gasCapability.getGasInTank(i);
				if (stack.isEmpty())
					continue;
				EBLang.text("")
					.add(EBLang.text("")
						.add(stack.getGasType()
							.getName(stack))
						.style(ChatFormatting.GRAY))
					.add(EBLang.text(" "))
					.add(EBLang.text(GasUnitFormat.format(stack.getAmount()))
						.style(ChatFormatting.AQUA))
					.forGoggles(tooltip, 1);
				empty = false;
			}
		}

		if (empty)
			tooltip.remove(headerIndex);
	}

	private static String fmt(double value) {
		return String.format("%.2f", value);
	}
}
