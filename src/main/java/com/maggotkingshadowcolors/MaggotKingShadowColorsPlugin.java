package com.maggotkingshadowcolors;

import com.google.inject.Provides;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.inject.Inject;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.GraphicsObject;
import net.runelite.api.JagexColor;
import net.runelite.api.Model;
import net.runelite.api.WorldView;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GraphicsObjectCreated;
import net.runelite.api.gameval.SpotanimID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

@Slf4j
@PluginDescriptor(
	name = "Maggot King Shadow Colors",
	description = "Recolors the shadows of the Maggot King's falling attacks",
	tags = {"maggot king", "shadow", "recolor", "color", "boss"}
)
public class MaggotKingShadowColorsPlugin extends Plugin
{
	// Maggot King shadows, observed in game: the first 10 of a screech, the screech rain and the falling blobs
	private static final Set<Integer> SHADOW_GRAPHICS = Set.of(
		SpotanimID.GARGBOSS_DEBRIS_SHADOW_120,
		SpotanimID.GARGBOSS_DEBRIS_SHADOW_60_DARK,
		SpotanimID.GARGBOSS_DEBRIS_SHADOW_90_DARK);

	// map region of the Maggot King arena
	private static final int ARENA_REGION = 11645;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private MaggotKingShadowColorsConfig config;

	private boolean inArena;

	private final List<GraphicsObject> shadows = new ArrayList<>();

	// Original face colors (colors1, colors2, colors3) of each shadow graphic, captured before the first recolor.
	// Kept for the plugin's lifetime so toggling the plugin never mistakes a recolored model for an original.
	private final Map<Integer, int[][]> originalColors = new HashMap<>();

	@Override
	protected void startUp()
	{
		clientThread.invoke(() -> inArena = isArenaLoaded());
	}

	@Override
	protected void shutDown()
	{
		shadows.clear();
		inArena = false;
		clientThread.invoke(this::restoreShadows);
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOADING)
		{
			// shadows belong to the scene being torn down
			shadows.clear();
		}
		else if (event.getGameState() == GameState.LOGGED_IN)
		{
			inArena = isArenaLoaded();
		}
	}

	@Subscribe
	public void onGraphicsObjectCreated(GraphicsObjectCreated event)
	{
		if (inArena && SHADOW_GRAPHICS.contains(event.getGraphicsObject().getId()))
		{
			shadows.add(event.getGraphicsObject());
		}
	}

	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (shadows.isEmpty())
		{
			return;
		}

		// models store unsigned 16-bit HSL; a negative short (hue >= 32) is read as a hidden-face marker
		final int hsl = JagexColor.rgbToHSL(config.shadowColor().getRGB(), 1.0d) & 0xFFFF;
		shadows.removeIf(GraphicsObject::finished);
		for (GraphicsObject shadow : shadows)
		{
			final Model model = shadow.getModel();
			if (model == null)
			{
				continue;
			}

			originalColors.computeIfAbsent(shadow.getId(), id -> new int[][]{
				copy(model.getFaceColors1()), copy(model.getFaceColors2()), copy(model.getFaceColors3())});

			recolor(model.getFaceColors1(), hsl);
			recolor(model.getFaceColors2(), hsl);
			recolor(model.getFaceColors3(), hsl);
		}
	}

	private void restoreShadows()
	{
		for (GraphicsObject graphicsObject : client.getGraphicsObjects())
		{
			final int[][] original = originalColors.get(graphicsObject.getId());
			final Model model = graphicsObject.getModel();
			if (original != null && model != null)
			{
				restore(model.getFaceColors1(), original[0]);
				restore(model.getFaceColors2(), original[1]);
				restore(model.getFaceColors3(), original[2]);
			}
		}
	}

	private boolean isArenaLoaded()
	{
		final WorldView wv = client.getTopLevelWorldView();
		if (wv == null)
		{
			return false;
		}
		for (int region : wv.getMapRegions())
		{
			if (region == ARENA_REGION)
			{
				return true;
			}
		}
		return false;
	}

	private static int[] copy(int[] colors)
	{
		return colors == null ? null : Arrays.copyOf(colors, colors.length);
	}

	private static void recolor(int[] colors, int hsl)
	{
		if (colors == null)
		{
			return;
		}

		for (int i = 0; i < colors.length; i++)
		{
			// negative values are markers (-1 flat shaded, -2 hidden face), leave them alone
			if (colors[i] >= 0)
			{
				colors[i] = hsl;
			}
		}
	}

	private static void restore(int[] colors, int[] original)
	{
		if (colors != null && original != null && colors.length == original.length)
		{
			System.arraycopy(original, 0, colors, 0, colors.length);
		}
	}

	@Provides
	MaggotKingShadowColorsConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(MaggotKingShadowColorsConfig.class);
	}
}
