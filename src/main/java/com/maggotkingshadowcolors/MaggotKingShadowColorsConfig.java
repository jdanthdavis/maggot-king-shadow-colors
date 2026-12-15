package com.maggotkingshadowcolors;

import java.awt.Color;
import net.runelite.client.config.Alpha;
import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;

@ConfigGroup(MaggotKingShadowColorsConfig.GROUP)
public interface MaggotKingShadowColorsConfig extends Config
{
	String GROUP = "maggotkingshadowcolors";

	@Alpha
	@ConfigItem(
		keyName = "shadowColor",
		name = "Shadow color",
		description = "The color the shadows are recolored to"
	)
	default Color shadowColor()
	{
		return new Color(0xFFDD78D3, true);
	}
}
