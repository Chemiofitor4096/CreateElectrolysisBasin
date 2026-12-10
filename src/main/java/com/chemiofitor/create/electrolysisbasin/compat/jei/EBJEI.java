package com.chemiofitor.create.electrolysisbasin.compat.jei;

import com.chemiofitor.create.electrolysisbasin.CreateElectrolysisBasin;
import com.chemiofitor.create.electrolysisbasin.index.EBBlocks;
import com.chemiofitor.create.electrolysisbasin.recipe.ElectrolysisRecipe;
import com.chemiofitor.create.electrolysisbasin.recipe.ElectrolysisRecipeType;
import com.simibubi.create.compat.jei.category.CreateRecipeCategory;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;

import net.minecraft.resources.ResourceLocation;


@JeiPlugin
public class EBJEI implements IModPlugin {
	private static final ResourceLocation UID =
		ResourceLocation.fromNamespaceAndPath(CreateElectrolysisBasin.MODID, "jei_plugin");

	private CreateRecipeCategory<ElectrolysisRecipe> electrolysis;

	@Override
	public ResourceLocation getPluginUid() {
		return UID;
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		electrolysis = new CreateRecipeCategory.Builder<>(ElectrolysisRecipe.class)
			.addTypedRecipes(ElectrolysisRecipeType.INFO)
			.catalyst(EBBlocks.ELECTROLYSIS_BASIN::get)
			.catalyst(EBBlocks.REFRACTORY_ELECTROLYSIS_BASIN::get)
			.itemIcon(EBBlocks.ELECTROLYSIS_BASIN.get())
			.emptyBackground(177, 100)
			.build(ElectrolysisRecipeType.ID, ElectrolysisCategory::new);
		registration.addRecipeCategories(electrolysis);
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		electrolysis.registerRecipes(registration);
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		electrolysis.registerCatalysts(registration);
	}
}
