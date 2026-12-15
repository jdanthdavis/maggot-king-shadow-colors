package com.maggotkingshadowcolors;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class MaggotKingShadowColorsPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(MaggotKingShadowColorsPlugin.class);
		RuneLite.main(args);
	}
}
