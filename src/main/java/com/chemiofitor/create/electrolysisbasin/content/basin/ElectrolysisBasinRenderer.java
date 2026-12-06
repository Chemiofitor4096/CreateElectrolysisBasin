package com.chemiofitor.create.electrolysisbasin.content.basin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.simibubi.create.foundation.blockEntity.renderer.SmartBlockEntityRenderer;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * 液面 + 盆内物品渲染，做法照 Create 的 {@code BasinRenderer}：
 * 输入/输出罐里的液体按总量算出一个液面高度，再按每种液体占的比例横向切分绘制；
 * 物品沿着液面摆一圈，通电时缓慢旋转，数量多的会叠成一小堆。
 */
public class ElectrolysisBasinRenderer extends SmartBlockEntityRenderer<ElectrolysisBasinBlockEntity> {

	public ElectrolysisBasinRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void renderSafe(ElectrolysisBasinBlockEntity basin, float partialTicks, PoseStack ms,
			MultiBufferSource buffer, int light, int overlay) {
		super.renderSafe(basin, partialTicks, ms, buffer, light, overlay);

		float fluidSurface = renderFluids(basin, partialTicks, ms, buffer, light, overlay);
		renderItems(basin, ms, buffer, light, overlay, fluidSurface);
	}

	protected float renderFluids(ElectrolysisBasinBlockEntity basin, float partialTicks, PoseStack ms,
			MultiBufferSource buffer, int light, int overlay) {
		SmartFluidTankBehaviour inputFluids = basin.getBehaviour(SmartFluidTankBehaviour.INPUT);
		SmartFluidTankBehaviour outputFluids = basin.getBehaviour(SmartFluidTankBehaviour.OUTPUT);
		SmartFluidTankBehaviour[] tanks = { inputFluids, outputFluids };
		float totalUnits = basin.getTotalFluidUnits(partialTicks);
		if (totalUnits < 1)
			return 0;

		float fluidLevel = Mth.clamp(totalUnits / 2000, 0, 1);
		// 非线性：液面越低越平缓，视觉上更像 Basin
		fluidLevel = 1 - ((1 - fluidLevel) * (1 - fluidLevel));

		float xMin = 2 / 16f;
		float xMax = 2 / 16f;
		final float yMin = 2 / 16f;
		final float yMax = yMin + 12 / 16f * fluidLevel;
		final float zMin = 2 / 16f;
		final float zMax = 14 / 16f;

		for (SmartFluidTankBehaviour behaviour : tanks) {
			if (behaviour == null)
				continue;
			for (TankSegment tankSegment : behaviour.getTanks()) {
				FluidStack renderedFluid = tankSegment.getRenderedFluid();
				if (renderedFluid.isEmpty())
					continue;
				float units = tankSegment.getTotalUnits(partialTicks);
				if (units < 1)
					continue;

				float partial = Mth.clamp(units / totalUnits, 0, 1);
				xMax += partial * 12 / 16f;
				NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(renderedFluid, xMin, yMin, zMin, xMax, yMax, zMax,
					buffer, ms, light, false, false);

				xMin = xMax;
			}
		}

		return yMax;
	}

	/** 盆里物品沿液面摆一圈，和 Create 的工作盆一致。 */
	protected void renderItems(ElectrolysisBasinBlockEntity basin, PoseStack ms, MultiBufferSource buffer,
			int light, int overlay, float fluidSurface) {
		IItemHandlerModifiable inv = basin.itemCapability;
		if (inv == null)
			return;

		int itemCount = 0;
		for (int slot = 0; slot < inv.getSlots(); slot++)
			if (!inv.getStackInSlot(slot).isEmpty())
				itemCount++;
		if (itemCount == 0)
			return;

		float level = Mth.clamp(fluidSurface - .3f, .125f, .6f);
		float time = AnimationTickHolder.getRenderTime(basin.getLevel());
		boolean active = Math.abs(basin.getDisplayCurrent()) > 0.01f;
		// 工作时慢慢转，闲置时保持静止，避免看起来像一直在搅
		float rotation = active ? time * 2f % 360f : 0;

		ms.pushPose();
		ms.translate(.5f, .2f, .5f);
		ms.mulPose(Axis.YP.rotationDegrees(rotation));

		RandomSource r = RandomSource.create(basin.getBlockPos().hashCode());
		Vec3 baseVector = itemCount == 1 ? new Vec3(0, level, 0) : new Vec3(.125f, level, 0);
		float anglePartition = 360f / itemCount;
		int remaining = itemCount;

		for (int slot = 0; slot < inv.getSlots(); slot++) {
			ItemStack stack = inv.getStackInSlot(slot);
			if (stack.isEmpty())
				continue;

			ms.pushPose();
			if (fluidSurface > 0)
				ms.translate(0,
					(Mth.sin(time / 12f + anglePartition * remaining) + 1.5f) * (1 / 32f), 0);

			Vec3 itemPosition = VecHelper.rotate(baseVector, anglePartition * remaining, Direction.Axis.Y);
			ms.translate(itemPosition.x, itemPosition.y, itemPosition.z);
			ms.mulPose(Axis.YP.rotationDegrees(anglePartition * remaining + 35));
			ms.mulPose(Axis.XP.rotationDegrees(65));

			for (int i = 0; i <= stack.getCount() / 8; i++) {
				ms.pushPose();
				Vec3 vec = VecHelper.offsetRandomly(Vec3.ZERO, r, 1 / 16f);
				ms.translate(vec.x, vec.y, vec.z);
				renderItem(ms, buffer, light, overlay, stack);
				ms.popPose();
			}
			ms.popPose();

			remaining--;
		}

		ms.popPose();
	}

	protected void renderItem(PoseStack ms, MultiBufferSource buffer, int light, int overlay, ItemStack stack) {
		Minecraft mc = Minecraft.getInstance();
		mc.getItemRenderer()
			.renderStatic(stack, ItemDisplayContext.GROUND, light, overlay, ms, buffer, mc.level, 0);
	}

	@Override
	public int getViewDistance() {
		return 16;
	}
}
