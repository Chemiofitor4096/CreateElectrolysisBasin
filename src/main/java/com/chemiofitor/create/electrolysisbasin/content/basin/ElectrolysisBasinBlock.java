package com.chemiofitor.create.electrolysisbasin.content.basin;

import com.chemiofitor.create.electrolysisbasin.index.EBBlockEntities;
import com.simibubi.create.AllShapes;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.core.BlockPos;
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
import net.minecraft.world.phys.shapes.VoxelShape;

import net.neoforged.neoforge.items.ItemHandlerHelper;

import org.patryk3211.powergrid.electricity.base.HorizontalElectricBlock;
import org.patryk3211.powergrid.electricity.deviceconnector.IAcceptConnector;

/**
 * 电解工作盆。
 *
 * <p>外形/交互借用 Create 的 Basin（模型直接指向 {@code create:block/basin/*}），
 * 自身不带接线柱：靠 Power Grid 的"设备接线器"贴四个水平面接电，
 * 接线器的两端子会桥接到本方块实体的两个电路节点。
 */
public class ElectrolysisBasinBlock extends HorizontalElectricBlock
		implements IBE<ElectrolysisBasinBlockEntity>, IAcceptConnector {

	public ElectrolysisBasinBlock(Properties properties) {
		super(properties);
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
		return AllShapes.BASIN_BLOCK_SHAPE;
	}

	@Override
	public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return AllShapes.BASIN_RAYTRACE_SHAPE;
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
