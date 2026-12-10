package com.chemiofitor.create.electrolysisbasin.content.basin;

import com.chemiofitor.create.electrolysisbasin.EBConfig;
import com.chemiofitor.create.electrolysisbasin.index.EBBlockEntities;
import com.simibubi.create.AllShapes;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.fluid.FluidHelper;

import java.util.List;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.neoforge.items.ItemHandlerHelper;

import org.patryk3211.powergrid.electricity.base.HorizontalElectricBlock;
import org.patryk3211.powergrid.electricity.base.IDecoratedTerminal;
import org.patryk3211.powergrid.electricity.base.TerminalBoundingBox;
import org.patryk3211.powergrid.electricity.base.ThermalBehaviour;
import org.patryk3211.powergrid.electricity.deviceconnector.IAcceptConnector;
import org.patryk3211.powergrid.electricity.info.IHaveElectricProperties;
import org.patryk3211.powergrid.electricity.info.Power;

/**
 * 电解工作盆。
 *
 * <p>外形/交互借用 Create 的 Basin（模型直接指向 {@code create:block/basin/*}），
 * 自身不带接线柱：靠 Power Grid 的"设备接线器"贴四个水平面接电，
 * 接线器的两端子会桥接到本方块实体的两个电路节点。
 */
public class ElectrolysisBasinBlock extends HorizontalElectricBlock
		implements IBE<ElectrolysisBasinBlockEntity>, IAcceptConnector, IHaveElectricProperties {

	/**
	 * 模型里两个 Pin 的位置（Blockbench 坐标，y 向上）：
	 * 南面 [6,8,15]→[10,10,17]，北面 [6,8,-1]→[10,10,1]。
	 * 这里按"北面"定义，其余朝向由 {@link HorizontalElectricBlock#horizontalNorthTerminals} 旋转。
	 */
	private static final TerminalBoundingBox[] TERMINALS_NORTH = {
			new TerminalBoundingBox(IDecoratedTerminal.POSITIVE, 6, 8, -1, 10, 10, 1)
					.withColor(IDecoratedTerminal.RED),
			new TerminalBoundingBox(IDecoratedTerminal.NEGATIVE, 6, 8, 15, 10, 10, 17)
					.withColor(IDecoratedTerminal.BLUE)
	};

	private final BasinTier tier;

	public ElectrolysisBasinBlock(Properties properties, BasinTier tier) {
		super(properties);
		this.tier = tier;
		if (tier.hasTerminals()) {
			// 自带两个可接线的 Pin，同时把 Pin 并进方块形状（否则点不到凸出的部分）
			setTerminalCollection(HorizontalElectricBlock.horizontalNorthTerminals(this, TERMINALS_NORTH,
				AllShapes.BASIN_BLOCK_SHAPE));
		}
	}

	public BasinTier tier() {
		return tier;
	}

	/**
	 * 物品 tooltip 的属性段（按住 Shift 展开）。格式和交错电网的方块一致：
	 * 标签一行、数值一行，数值缩进一个空格。
	 */
	@Override
	public void appendProperties(ItemStack stack, Player player, List<Component> tooltip) {
		float overheat = tier.defaultOverheat();
		float dissipation = tier.defaultDissipation();
		if (EBConfig.SPEC.isLoaded()) {
			overheat = tier.settings().overheatTemperature().get().floatValue();
			dissipation = tier.settings().dissipationFactor().get().floatValue();
		}

		// 过热点
		tooltip.add(Component.translatable("electrolysisbasin.tooltip.overheat").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.literal(" " + String.format("%.0f", overheat) + " \u00b0C")
			.withStyle(ChatFormatting.RED));

		// 过热前能承受的最大电功率（和 ThermalBehaviour 的平衡公式一致）
		float maxPower = (overheat - ThermalBehaviour.STANDARD_TEMPERATURE) * dissipation;
		Power.max(maxPower, player, tooltip);

		// 储罐容量
		tooltip.add(Component.translatable("electrolysisbasin.tooltip.fluid_capacity").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.literal(" " + (tier.fluidTankCapacity() * 2) + " mB")
			.withStyle(ChatFormatting.DARK_AQUA));
		tooltip.add(Component.translatable("electrolysisbasin.tooltip.gas_capacity").withStyle(ChatFormatting.GRAY));
		tooltip.add(Component.literal(" " + (tier.gasTankVolume() * 3) + " L")
			.withStyle(ChatFormatting.DARK_AQUA));
	}

	@Override
	public Class<ElectrolysisBasinBlockEntity> getBlockEntityClass() {
		return ElectrolysisBasinBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ElectrolysisBasinBlockEntity> getBlockEntityType() {
		return EBBlockEntities.ELECTROLYSIS_BASIN.get();
	}

	// ---- 和 Create 的 Basin 一致的碰撞/交互形状 ----

	@Override
	public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		// 有接线柱时交给 ElectricBlock（它会返回盆体 + Pin 的合并形状）
		if (tier.hasTerminals())
			return super.getShape(state, level, pos, context);
		return AllShapes.BASIN_BLOCK_SHAPE;
	}

	@Override
	public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
		VoxelShape shape = AllShapes.BASIN_RAYTRACE_SHAPE;
		for (int i = 0; i < terminalCount(); i++) {
			if (terminal(state, i) instanceof TerminalBoundingBox box)
				shape = Shapes.or(shape, box.getShape());
		}
		return shape;
	}

	@Override
	public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return AllShapes.BASIN_COLLISION_SHAPE;
	}

	// ---- 接线器 ----

	@Override
	public boolean canConnect(LevelReader world, BlockPos pos, BlockState state, Direction side) {
		// 顶面留给投物品，底面朝地；接线器只能贴四个水平面
		return side.getAxis().isHorizontal();
	}

	@Override
	public boolean isPolarized() {
		// 让接线器显示红 "+" / 蓝 "−" 端子
		return true;
	}

	// ---- 交互 ----

	@Override
	protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
			Player player, InteractionHand hand, BlockHitResult hitResult) {
		return onBlockEntityUseItemOn(level, pos, be -> {
			if (stack.isEmpty())
				return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
			if (FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be))
				return ItemInteractionResult.SUCCESS;
			if (FluidHelper.tryFillItemFromBE(level, player, hand, stack, be))
				return ItemInteractionResult.SUCCESS;
			return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
		});
	}

	@Override
	public void updateEntityAfterFallOn(BlockGetter worldIn, Entity entityIn) {
		super.updateEntityAfterFallOn(worldIn, entityIn);
		if (!(entityIn instanceof ItemEntity itemEntity))
			return;
		if (!entityIn.isAlive())
			return;
		if (!worldIn.getBlockState(entityIn.blockPosition())
				.is(this))
			return;
		withBlockEntityDo(worldIn, entityIn.blockPosition(), be -> {
			ItemStack remainder = ItemHandlerHelper.insertItem(be.inputInventory, itemEntity.getItem()
				.copy(), false);
			if (remainder.isEmpty()) {
				itemEntity.discard();
				return;
			}
			itemEntity.setItem(remainder);
		});
	}
}
