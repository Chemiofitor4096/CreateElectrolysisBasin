package com.chemiofitor.create.electrolysisbasin.compat.kubejs;

import com.chemiofitor.create.electrolysisbasin.compat.kubejs.recipe.EBGasValue;
import com.chemiofitor.create.electrolysisbasin.compat.kubejs.recipe.EBRecipeComponents;
import com.chemiofitor.create.electrolysisbasin.compat.kubejs.recipe.EBRecipeSchemas;

import dev.latvian.mods.kubejs.plugin.KubeJSPlugin;
import dev.latvian.mods.kubejs.recipe.component.RecipeComponentTypeRegistry;
import dev.latvian.mods.kubejs.recipe.schema.RecipeSchemaRegistry;
import dev.latvian.mods.kubejs.script.BindingRegistry;

/**
 * KubeJS 插件入口：注册配方组件、电解配方 schema，以及 {@code EBGas} 绑定。
 *
 * <p>KubeJS 通过 jar 根目录的 {@code kubejs.plugins.txt} 发现这个类。
 */
public class EBKubeJSPlugin implements KubeJSPlugin {
	@Override
	public void registerRecipeComponents(RecipeComponentTypeRegistry registry) {
		EBRecipeComponents.register(registry);
	}

	@Override
	public void registerRecipeSchemas(RecipeSchemaRegistry registry) {
		EBRecipeSchemas.register(registry);
	}

	@Override
	public void registerBindings(BindingRegistry bindings) {
		bindings.add("EBGas", EBGasValue.class);
	}
}
