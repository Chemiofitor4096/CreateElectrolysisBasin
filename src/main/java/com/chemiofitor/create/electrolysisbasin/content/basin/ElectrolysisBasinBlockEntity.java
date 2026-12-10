package com.chemiofitor.create.electrolysisbasin.content.basin;

import com.chemiofitor.create.electrolysisbasin.EBConfig;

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
import net.ty.createcraftedbeginning.content.breezes.breezecooler.BreezeCoolerBlock;
import net.ty.createcraftedbeginning.content.breezes.breezecooler.BreezeCoolerBlockEntity;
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
	/** 当前批次的进度（0..1，1 = 一批）。连续产出时每 tick 按电流推进。 */
	private double progress;
	/** 当前批次抽到的物品产物（概率产物每批重抽一次）。 */
	private List<ItemStack> batchItemResults = List.of();
	private int recipeCooldown;
	private int syncCooldown;
	private int leakCooldown;
	/** 连续产出时每 tick 只有 1 GU 左右，攒一攒再排放，避免每 tick 播一次气声音效。 */
	private final java.util.Map<Holder<net.ty.createcraftedbeginning.api.gas.Gas>, Long> pendingVent = new java.util.HashMap<>();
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
	private float displayRecipeMinTemperature;
	private boolean displayCold;
	private boolean displayCooling;

	public ElectrolysisBasinBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		inputInventory = new SmartInventory(INPUT_SLOTS, this, 64, false);
		outputInventory = new SmartInventory(OUTPUT_SLOTS, this, 64, false).forbidInsertion();
		itemCapability = new CombinedInvWrapper(inputInventory, outputInventory);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours); // 电学 + 热学；buildCircuit 在 super 里被调用

		int fluidCapacity = tier().fluidTankCapacity();
		long gasVolume = tier().gasTankVolume();

		inputTank = new SmartFluidTankBehaviour(SmartFluidTankBehaviour.INPUT, this, 2, fluidCapacity, true)
			.whenFluidUpdates(this::notifyContentsChanged);
		outputTank = new SmartFluidTankBehaviour(SmartFluidTankBehaviour.OUTPUT, this, 2, fluidCapacity, true)
			.whenFluidUpdates(this::notifyContentsChanged)
			.forbidInsertion();
		behaviours.add(inputTank);
		behaviours.add(outputTank);

		inputGasTank = new SmartGasTankBehaviour(SmartGasTankBehaviour.INPUT, this, 3, gasVolume,
				GasPressure.REFERENCE_PRESSURE_PA, true)
			.whenTankUpdates(this::notifyContentsChanged);
		outputGasTank = new SmartGasTankBehaviour(SmartGasTankBehaviour.OUTPUT, this, 3, gasVolume,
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
		BasinTier tier = tier();
		// 服务端配置在客户端没加载，客户端改用档位自带的默认值
		if (!EBConfig.SPEC.isLoaded())
			return ThermalBehaviour.always(this, tier.defaultThermalMass(), tier.defaultDissipation(),
				tier.defaultOverheat());
		EBConfig.MachineSettings settings = tier.settings();
		return ThermalBehaviour.always(this,
			settings.thermalMass().get().floatValue(),
			settings.dissipationFactor().get().floatValue(),
			settings.overheatTemperature().get().floatValue());
	}

	/** 当前方块属于哪一档机器（决定热学、罐容和是否有接线柱）。 */
	public BasinTier tier() {
		return getBlockState().getBlock() instanceof ElectrolysisBasinBlock basin ? basin.tier() : BasinTier.STANDARD;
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

		// 盆下方的烈焰人燃烧室：直接往热学系统注入功率
		applyExternalHeat();
		// 正下方的冷源（旋风人冷却器）按负功率降温
		applyCooling();

		if (--recipeCooldown <= 0) {
			recipeCooldown = 10;
			refreshRecipe();
		}

		// 有配方就通电：即使温度不够或输出堵塞，电流也该继续加热
		if (cell != null) {
			cell.setCell(currentRecipe == null ? 0f : (float) currentRecipe.voltage(),
					currentRecipe == null ? 1f : (float) currentRecipe.resistance(), currentRecipe != null);
		}
		if (thermalBehaviour != null)
			displayTemperature = thermalBehaviour.getTemperature();

		displayCold = currentRecipe != null && displayTemperature < currentRecipe.minTemperature();

		if (currentRecipe != null) {
			if (EBConfig.CONTINUOUS_OUTPUT.get())
				produceContinuously();
			else
				produceBatched();
		} else {
			outputBlocked = false;
		}

		if (++syncCooldown >= 10) {
			syncCooldown = 0;
			flushVent();
			sendData();
		}
	}

	/**
	 * 正下方的冷源：旋风人冷却器处于 CHILLED 时，按配置的瓦数作为负功率注入热学。
	 * 温度不会降到环境温度以下。
	 */
	private void applyCooling() {
		if (thermalBehaviour == null || level == null) {
			displayCooling = false;
			return;
		}
		if (!(level.getBlockEntity(worldPosition.below()) instanceof BreezeCoolerBlockEntity cooler)
			|| cooler.getFrostLevel() != BreezeCoolerBlock.FrostLevel.CHILLED) {
			displayCooling = false;
			return;
		}
		double watts = EBConfig.COOLING_SOURCE_WATTS.get();
		if (watts <= 0) {
			displayCooling = false;
			return;
		}

		// 允许降到环境温度以下；只在接近绝对零度时按剩余温差节流，避免触发热学的重置保护
		float temperature = thermalBehaviour.getTemperature();
		double headroom = temperature - ABSOLUTE_ZERO_MARGIN;
		if (headroom <= 0) {
			displayCooling = false;
			return;
		}
		double mass = thermalMass();
		double maxCooling = headroom * 20.0 * mass;
		thermalBehaviour.applyTickPower(-Math.min(watts, maxCooling));
		displayCooling = true;
	}

	/** 绝对零度安全边界：低于它热学系统会把温度重置回环境温度，所以这里提前节流。 */
	private static final double ABSOLUTE_ZERO_MARGIN = -273.0;

	/** 当前档位的热质量（客户端读不到服务端配置时用档位默认值）。 */
	private double thermalMass() {
		BasinTier tier = tier();
		return EBConfig.SPEC.isLoaded() ? tier.settings().thermalMass().get() : tier.defaultThermalMass();
	}

	/** 盆下方烈焰人燃烧室的加热功率，按配置折算成瓦特注入热学。 */
	private void applyExternalHeat() {
		if (thermalBehaviour == null)
			return;
		double watts = switch (getHeatLevel()) {
			case SEETHING -> EBConfig.BLAZE_SEETHING_WATTS.get();
			case KINDLED -> EBConfig.BLAZE_KINDLED_WATTS.get();
			default -> 0;
		};
		if (watts > 0)
			thermalBehaviour.applyTickPower(watts);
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
		outputBlocked = false;
		if (best != previous) {
			progress = 0;
			batchItemResults = best == null ? List.of() : best.rollResults(level.random);
		}

		displayHasRecipe = best != null;
		if (best != null) {
			displayRecipeVoltage = (float) best.voltage();
			displayRecipeResistance = (float) best.resistance();
			displayRecipeCharge = best.charge();
			displayRecipeMinTemperature = (float) best.minTemperature();
			displayCold = displayTemperature < best.minTemperature();
		} else {
			displayRecipeVoltage = 0;
			displayRecipeResistance = 0;
			displayRecipeCharge = 0;
			displayRecipeMinTemperature = 0;
			displayCold = false;
		}

		// 只有真的在通流、在产出气体、温度够且没堵塞时才提示逸散
		displayVenting = best != null && !best.getGasResults().isEmpty() && canVent()
			&& !outputBlocked && !displayCold && Math.abs(displayCurrent) > 0.01f;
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

		// 连续产出时按 tick 小口消耗，只要还有一点原料就继续匹配；
		// 整批模式仍然要求凑够一整批，避免产出和消耗对不上。
		boolean continuous = EBConfig.CONTINUOUS_OUTPUT.get();
		for (SizedFluidIngredient ingredient : recipe.getFluidIngredients())
			if (countFluid(ingredient) < (continuous ? 1 : ingredient.amount()))
				return false;

		// 盆里不能有配方用不上的流体：否则像熔岩 + 水这种情况会把熔岩“无视”掉直接电解水
		IFluidHandler fluidHandler = inputTank.getCapability();
		for (int i = 0; i < fluidHandler.getTanks(); i++) {
			FluidStack stack = fluidHandler.getFluidInTank(i);
			if (stack.isEmpty())
				continue;
			boolean accepted = false;
			for (SizedFluidIngredient ingredient : recipe.getFluidIngredients())
				if (ingredient.test(stack)) {
					accepted = true;
					break;
				}
			if (!accepted)
				return false;
		}

		for (SizedGasIngredient ingredient : recipe.getGasIngredients())
			if (countGas(ingredient) < (continuous ? 1 : ingredient.amount()))
				return false;

		// 气体同理：输入罐里不能有配方用不上的气体
		GasHandler gasHandler = inputGasTank.getCapability();
		for (int i = 0; i < gasHandler.getTanks(); i++) {
			GasStack stack = gasHandler.getGasInTank(i);
			if (stack.isEmpty())
				continue;
			boolean accepted = false;
			for (SizedGasIngredient ingredient : recipe.getGasIngredients())
				if (ingredient.test(stack)) {
					accepted = true;
					break;
				}
			if (!accepted)
				return false;
		}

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

	/** 把待排放的气体攒起来，每 10 tick 刷一次。 */
	private void queueVent(Holder<net.ty.createcraftedbeginning.api.gas.Gas> gas, long amount) {
		if (amount > 0)
			pendingVent.merge(gas, amount, Long::sum);
	}

	private void flushVent() {
		if (pendingVent.isEmpty())
			return;
		pendingVent.forEach((gas, amount) -> {
			if (amount > 0)
				ventGas(gas, amount);
		});
		pendingVent.clear();
	}

	/** 用机巧新生的气体释放管线排掉多余气体（带它自己的音效/轮廓反馈）。 */
	private void ventGas(Holder<net.ty.createcraftedbeginning.api.gas.Gas> gas, long amount) {
		if (amount <= 0 || !(level instanceof ServerLevel serverLevel))
			return;
		GasReleaseService.release(serverLevel, GasReleaseRequest.radial(new GasStack(gas, amount),
			worldPosition.above(), GasReleaseCause.OVERFLOW));
	}

	/** 连续产出：每 tick 按电流推进批次进度，按比例逐个补足产物。 */
	private void produceContinuously() {
		ElectrolysisRecipe recipe = currentRecipe;
		double amps = Math.abs(displayCurrent);
		if (amps < 1e-4 || displayCold)
			return;

		double scale = tier().settings().outputScale().get();
		double delta = amps * TICK_SECONDS * scale / recipe.charge();

		// 一 tick 的电荷可能超过一整批（批次很小时），所以按剩余批次循环推进
		boolean changed = false;
		int guard = 0;
		while (delta > 1e-9 && guard++ < 64) {
			double step = Math.min(delta, 1.0 - progress);
			if (step <= 1e-9)
				break;
			if (!produceFraction(recipe, step))
				break;

			progress += step;
			delta -= step;
			changed = true;

			if (progress >= 1.0 - 1e-9) {
				progress = 0;
				rollBatch(recipe);
			}
		}

		if (changed)
			setChanged();
	}

	/** 推进 step（0..1 批）并结算这一小段的产物与消耗；放不下时返回 false。 */
	private boolean produceFraction(ElectrolysisRecipe recipe, double step) {
		double from = progress;
		double to = progress + step;

		List<ItemStack> itemResults = batchItemResults;
		int[] itemOut = new int[itemResults.size()];
		for (int i = 0; i < itemResults.size(); i++) {
			int units = itemResults.get(i).getCount();
			itemOut[i] = (int) Math.floor(to * units) - (int) Math.floor(from * units);
		}

		List<FluidStack> fluidResults = recipe.getFluidResults();
		int[] fluidOut = new int[fluidResults.size()];
		for (int i = 0; i < fluidResults.size(); i++) {
			int amount = fluidResults.get(i).getAmount();
			fluidOut[i] = (int) Math.floor(to * amount) - (int) Math.floor(from * amount);
		}

		List<GasStack> gasResults = recipe.getGasResults();
		long[] gasOut = new long[gasResults.size()];
		for (int i = 0; i < gasResults.size(); i++) {
			long amount = gasResults.get(i).getAmount();
			gasOut[i] = (long) Math.floor(to * amount) - (long) Math.floor(from * amount);
		}

		// 输入按同一比例消耗
		List<Ingredient> itemInputs = recipe.getIngredients();
		int[] itemIn = new int[itemInputs.size()];
		for (int i = 0; i < itemInputs.size(); i++)
			itemIn[i] = (int) Math.floor(to) - (int) Math.floor(from);

		List<SizedFluidIngredient> fluidInputs = recipe.getFluidIngredients();
		int[] fluidIn = new int[fluidInputs.size()];
		for (int i = 0; i < fluidInputs.size(); i++) {
			int amount = fluidInputs.get(i).amount();
			fluidIn[i] = (int) Math.floor(to * amount) - (int) Math.floor(from * amount);
		}

		List<SizedGasIngredient> gasInputs = recipe.getGasIngredients();
		long[] gasIn = new long[gasInputs.size()];
		for (int i = 0; i < gasInputs.size(); i++) {
			long amount = gasInputs.get(i).amount();
			gasIn[i] = (long) Math.floor(to * amount) - (long) Math.floor(from * amount);
		}

		if (!hasInputs(itemInputs, itemIn, fluidInputs, fluidIn, gasInputs, gasIn))
			return false;

		if (!canAcceptPartial(itemResults, itemOut, fluidResults, fluidOut, gasResults, gasOut)) {
			outputBlocked = true;
			return false;
		}
		outputBlocked = false;

		consumeInputs(itemInputs, itemIn, fluidInputs, fluidIn, gasInputs, gasIn);
		emitOutputs(itemResults, itemOut, fluidResults, fluidOut, gasResults, gasOut);
		return true;
	}

	/** 关闭连续产出时退回整批产出。 */
	private void produceBatched() {
		ElectrolysisRecipe recipe = currentRecipe;
		double amps = Math.abs(displayCurrent);
		if (amps < 1e-4 || displayCold)
			return;

		double scale = tier().settings().outputScale().get();
		progress += amps * TICK_SECONDS * scale / recipe.charge();
		if (progress < 1.0)
			return;

		if (tryProcess(recipe)) {
			progress -= 1.0;
			outputBlocked = false;
			setChanged();
		} else {
			progress = 1.0;
			outputBlocked = true;
		}
	}

	private void rollBatch(ElectrolysisRecipe recipe) {
		batchItemResults = recipe.rollResults(level.random);
	}

	private boolean hasInputs(List<Ingredient> itemInputs, int[] itemIn, List<SizedFluidIngredient> fluidInputs,
			int[] fluidIn, List<SizedGasIngredient> gasInputs, long[] gasIn) {
		int[] available = new int[inputInventory.getSlots()];
		for (int slot = 0; slot < available.length; slot++)
			available[slot] = inputInventory.getStackInSlot(slot).getCount();

		for (int i = 0; i < itemInputs.size(); i++) {
			int need = itemIn[i];
			for (int slot = 0; slot < available.length && need > 0; slot++) {
				ItemStack stack = inputInventory.getStackInSlot(slot);
				if (available[slot] <= 0 || stack.isEmpty() || !itemInputs.get(i).test(stack))
					continue;
				int take = Math.min(need, available[slot]);
				available[slot] -= take;
				need -= take;
			}
			if (need > 0)
				return false;
		}

		for (int i = 0; i < fluidInputs.size(); i++)
			if (fluidIn[i] > 0 && countFluid(fluidInputs.get(i)) < fluidIn[i])
				return false;

		for (int i = 0; i < gasInputs.size(); i++)
			if (gasIn[i] > 0 && countGas(gasInputs.get(i)) < gasIn[i])
				return false;

		return true;
	}

	private void consumeInputs(List<Ingredient> itemInputs, int[] itemIn, List<SizedFluidIngredient> fluidInputs,
			int[] fluidIn, List<SizedGasIngredient> gasInputs, long[] gasIn) {
		for (int i = 0; i < itemInputs.size(); i++)
			for (int n = 0; n < itemIn[i]; n++)
				extractItem(itemInputs.get(i));

		for (int i = 0; i < fluidInputs.size(); i++)
			if (fluidIn[i] > 0)
				drainFluid(fluidInputs.get(i), fluidIn[i]);

		for (int i = 0; i < gasInputs.size(); i++)
			if (gasIn[i] > 0)
				drainGas(gasInputs.get(i), gasIn[i]);
	}

	private boolean canAcceptPartial(List<ItemStack> itemResults, int[] itemOut, List<FluidStack> fluidResults,
			int[] fluidOut, List<GasStack> gasResults, long[] gasOut) {
		outputInventory.allowInsertion();
		outputTank.allowInsertion();
		outputGasTank.allowInsertion();
		try {
			for (int i = 0; i < itemOut.length; i++) {
				if (itemOut[i] <= 0)
					continue;
				ItemStack stack = itemResults.get(i).copyWithCount(itemOut[i]);
				if (!ItemHandlerHelper.insertItemStacked(outputInventory, stack, true).isEmpty())
					return false;
			}

			IFluidHandler fluids = outputTank.getCapability();
			for (int i = 0; i < fluidOut.length; i++) {
				if (fluidOut[i] <= 0)
					continue;
				FluidStack stack = fluidResults.get(i).copyWithAmount(fluidOut[i]);
				if (fluids.fill(stack, IFluidHandler.FluidAction.SIMULATE) != fluidOut[i])
					return false;
			}

			if (!canVent()) {
				GasHandler gases = outputGasTank.getCapability();
				for (int i = 0; i < gasOut.length; i++) {
					if (gasOut[i] <= 0)
						continue;
					GasStack stack = new GasStack(gasResults.get(i).getGasHolder(), gasOut[i]);
					if (gases.fill(stack, GasAction.SIMULATE) < gasOut[i])
						return false;
				}
			}

			return true;
		} finally {
			outputInventory.forbidInsertion();
			outputTank.forbidInsertion();
			outputGasTank.forbidInsertion();
		}
	}

	private void emitOutputs(List<ItemStack> itemResults, int[] itemOut, List<FluidStack> fluidResults,
			int[] fluidOut, List<GasStack> gasResults, long[] gasOut) {
		outputInventory.allowInsertion();
		outputTank.allowInsertion();
		outputGasTank.allowInsertion();
		try {
			for (int i = 0; i < itemOut.length; i++)
				if (itemOut[i] > 0)
					ItemHandlerHelper.insertItemStacked(outputInventory, itemResults.get(i).copyWithCount(itemOut[i]),
						false);

			IFluidHandler fluids = outputTank.getCapability();
			for (int i = 0; i < fluidOut.length; i++)
				if (fluidOut[i] > 0)
					fluids.fill(fluidResults.get(i).copyWithAmount(fluidOut[i]), IFluidHandler.FluidAction.EXECUTE);

			GasHandler gases = outputGasTank.getCapability();
			boolean venting = canVent();
			for (int i = 0; i < gasOut.length; i++) {
				if (gasOut[i] <= 0)
					continue;
				if (venting) {
					queueVent(gasResults.get(i).getGasHolder(), gasOut[i]);
				} else {
					long filled = gases.fill(new GasStack(gasResults.get(i).getGasHolder(), gasOut[i]),
						GasAction.EXECUTE);
					long leftover = gasOut[i] - filled;
					if (leftover > 0)
						ventGas(gasResults.get(i).getGasHolder(), leftover);
				}
			}
		} finally {
			outputInventory.forbidInsertion();
			outputTank.forbidInsertion();
			outputGasTank.forbidInsertion();
		}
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

	/** 当前批次进度（0..1）。 */
	public double getProgress() {
		return progress;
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
		progress = compound.getDouble("Progress");
		// 旧版本可能把 progress 累到 1 以上，这里归一化
		if (!Double.isFinite(progress) || progress < 0)
			progress = 0;
		progress -= Math.floor(progress);
		displayVoltage = compound.getFloat("Voltage");
		displayCurrent = compound.getFloat("Current");
		displayPower = compound.getFloat("Power");
		displayTemperature = compound.getFloat("Temperature");
		displayHasRecipe = compound.getBoolean("HasRecipe");
		displayVenting = compound.getBoolean("Venting");
		displayRecipeVoltage = compound.getFloat("RecipeVoltage");
		displayRecipeResistance = compound.getFloat("RecipeResistance");
		displayRecipeCharge = compound.getDouble("RecipeCharge");
		displayRecipeMinTemperature = compound.getFloat("RecipeMinTemperature");
		displayCold = compound.getBoolean("Cold");
		displayCooling = compound.getBoolean("Cooling");
	}

	@Override
	public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
		super.write(compound, registries, clientPacket);
		compound.put("InputItems", inputInventory.serializeNBT(registries));
		compound.put("OutputItems", outputInventory.serializeNBT(registries));
		compound.putDouble("Progress", progress);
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
		compound.putFloat("RecipeMinTemperature", displayRecipeMinTemperature);
		compound.putBoolean("Cold", displayCold);
		compound.putBoolean("Cooling", displayCooling);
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
		if (displayHasRecipe && displayCold)
			EBLang.translate("gui.cold", fmt(displayRecipeMinTemperature))
				.style(ChatFormatting.GOLD)
				.forGoggles(tooltip, 1);
		if (displayCooling)
			EBLang.translate("gui.cooling")
				.style(ChatFormatting.AQUA)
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
