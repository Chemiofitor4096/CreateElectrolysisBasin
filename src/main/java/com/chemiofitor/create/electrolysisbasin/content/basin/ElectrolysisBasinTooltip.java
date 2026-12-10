package com.chemiofitor.create.electrolysisbasin.content.basin;

import com.simibubi.create.foundation.item.TooltipModifier;

import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import org.patryk3211.powergrid.electricity.info.ElectricPropertiesUtils;
import org.patryk3211.powergrid.electricity.info.IHaveElectricProperties;

/**
 * 把 {@link IHaveElectricProperties} 接到 Create 的物品 tooltip 系统上。
 *
 * <p>和交错电网自己的方块一样：不按 Shift 只显示一行「按住 Shift 查看属性」，
 * 按住后由方块自己往 tooltip 里加内容。
 */
public class ElectrolysisBasinTooltip implements TooltipModifier {
	private final IHaveElectricProperties properties;

	public ElectrolysisBasinTooltip(IHaveElectricProperties properties) {
		this.properties = properties;
	}

	@Override
	public void modify(ItemTooltipEvent context) {
		ElectricPropertiesUtils.modify(properties, context.getItemStack(), context.getEntity(), context.getFlags(),
			context.getToolTip());
	}
}
