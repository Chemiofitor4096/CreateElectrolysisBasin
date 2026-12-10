package com.chemiofitor.create.electrolysisbasin.compat.jei;

import java.util.Arrays;
import java.util.List;

import com.chemiofitor.create.electrolysisbasin.recipe.ElectrolysisRecipe;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.gui.AllGuiTextures;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.crafting.Ingredient;

import mezz.jei.api.neoforge.NeoForgeTypes;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import net.ty.createcraftedbeginning.api.gas.GasStack;
import net.ty.createcraftedbeginning.compat.jei.CCBJEIPlugin;
import net.ty.createcraftedbeginning.gas.visual.GasUnitFormat;
import net.ty.createcraftedbeginning.recipe.gas.ingredient.SizedGasIngredient;

/**
 * 电解工作盆的 JEI 分类。
 *
 * <p>布局：左边一列输入（流体 / 物品 / 气体），中间箭头，右边输出（物品 / 流体 / 气体），
 * 底部一行写电解槽参数（分解电压 / 槽电阻 / 所需电荷）。气体用的是机巧新生的 JEI 原料类型，
 * 所以渲染直接复用它的 GasStackRenderer。
 */
public class ElectrolysisCategory extends CreateRecipeCategory<ElectrolysisRecipe> {
	/** 输入两列（27、8），输出两列（131、150），每列向上排列，最多三行。 */
	private static final int INPUT_X = 27;
	private static final int OUTPUT_X = 131;
	private static final int ROW_Y = 51;

	private final AnimatedElectrolysisBasin basin = new AnimatedElectrolysisBasin();

	public ElectrolysisCategory(Info<ElectrolysisRecipe> info) {
		super(info);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, ElectrolysisRecipe recipe, IFocusGroup focuses) {
		int in = 0;
		for (SizedFluidIngredient fluid : recipe.getFluidIngredients()) {
			addFluidSlot(builder, inputX(in), inputY(in), fluid);
			in++;
		}
		for (Ingredient item : recipe.getIngredients()) {
			builder.addSlot(RecipeIngredientRole.INPUT, inputX(in), inputY(in))
				.setBackground(getRenderedSlot(), -1, -1)
				.addIngredients(item);
			in++;
		}
		for (SizedGasIngredient gas : recipe.getGasIngredients()) {
			builder.addSlot(RecipeIngredientRole.INPUT, inputX(in), inputY(in))
				.setBackground(getRenderedSlot(), -1, -1)
				.addIngredients(CCBJEIPlugin.GAS_STACK, Arrays.asList(gas.getGases()))
				.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.literal(
					GasUnitFormat.format(gas.amount()))
					.withStyle(ChatFormatting.AQUA)));
			in++;
		}

		int out = 0;
		for (ProcessingOutput output : recipe.getRollableResults()) {
			builder.addSlot(RecipeIngredientRole.OUTPUT, outputX(out), outputY(out))
				.setBackground(getRenderedSlot(output), -1, -1)
				.addItemStack(output.getStack())
				.addRichTooltipCallback(addStochasticTooltip(output));
			out++;
		}
		for (FluidStack fluid : recipe.getFluidResults()) {
			builder.addSlot(RecipeIngredientRole.OUTPUT, outputX(out), outputY(out))
				.setBackground(getRenderedSlot(), -1, -1)
				.addIngredient(NeoForgeTypes.FLUID_STACK, fluid)
				.setFluidRenderer(Math.max(fluid.getAmount(), 1), false, 16, 16);
			out++;
		}
		for (GasStack gas : recipe.getGasResults()) {
			builder.addSlot(RecipeIngredientRole.OUTPUT, outputX(out), outputY(out))
				.setBackground(getRenderedSlot(), -1, -1)
				.addIngredients(CCBJEIPlugin.GAS_STACK, List.of(gas))
				.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.literal(gasFormat(gas))
					.withStyle(ChatFormatting.AQUA)));
			out++;
		}
	}

	@Override
	public void draw(ElectrolysisRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
			double mouseY) {
		AllGuiTextures.JEI_SHADOW.render(graphics, 61, 41);
		AllGuiTextures.JEI_LONG_ARROW.render(graphics, 52, ROW_Y + 3);

		// 工作盆画在正中间，盆口冒气泡（坐标对齐 Create 的 PressingCategory）
		// 低温配方用标准盆，高温配方换成耐热盆
		basin.draw(graphics, getWidth() / 2 - 17, 22, recipe.minTemperature() > 250f);

		// 只标注电解电压和槽电阻（电荷量不显示，玩家用仪表测）
		Component info = Component.translatable("electrolysisbasin.jei.cell",
			String.format("%.2f", recipe.voltage()),
			String.format("%.2f", recipe.resistance()))
			.withStyle(Style.EMPTY.withColor(0x8B8B8B));
		if (recipe.minTemperature() > 0)
			info = info.copy()
				.append(Component.literal(String.format("   \u2265 %.0f \u00b0C", recipe.minTemperature()))
					.withStyle(Style.EMPTY.withColor(0xFF5555)));
		var font = Minecraft.getInstance().font;
		graphics.drawString(font, info, (getWidth() - font.width(info)) / 2, 84, 0x8B8B8B, false);
	}

	/** 输入从右往左排两列：27、8，行向上。 */
	private static int inputX(int index) {
		return INPUT_X - 19 * (index % 2);
	}

	private static int inputY(int index) {
		return ROW_Y - 19 * (index / 2);
	}

	private static int outputX(int index) {
		return OUTPUT_X + 19 * (index % 2);
	}

	private static int outputY(int index) {
		return ROW_Y - 19 * (index / 2);
	}

	private static String gasFormat(GasStack gas) {
		return GasUnitFormat.format(gas.getAmount());
	}
}
