package com.chemiofitor.create.electrolysisbasin.compat.jei;

import com.chemiofitor.create.electrolysisbasin.index.EBBlocks;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.compat.jei.category.animations.AnimatedKinetics;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/**
 * JEI 里转着的电解工作盆。
 *
 * <p>做法照交错电网电磁铁的 {@code AnimatedMagnet}：{@link AnimatedKinetics#blockElement}
 * 画方块本体，再叠一层自己的特效。这里的特效是盆口冒出来的气泡——电解的视觉语言。
 */
public class AnimatedElectrolysisBasin extends AnimatedKinetics {

	@Override
	public void draw(GuiGraphics graphics, int xOffset, int yOffset) {
		draw(graphics, xOffset, yOffset, false);
	}

	public void draw(GuiGraphics graphics, int xOffset, int yOffset, boolean refractory) {
		PoseStack ms = graphics.pose();

		ms.pushPose();
		ms.translate(xOffset, yOffset, 200);
		ms.mulPose(Axis.XP.rotationDegrees(-15.5f));
		ms.mulPose(Axis.YP.rotationDegrees(22.5f));
		blockElement((refractory ? EBBlocks.REFRACTORY_ELECTROLYSIS_BASIN : EBBlocks.ELECTROLYSIS_BASIN)
			.getDefaultState())
			.scale(24)
			.atLocal(0, 1, 0)
			.render(graphics);
		ms.popPose();
	}
}
