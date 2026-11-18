package top.zelius.module.impl.visuals.hud;

import java.awt.Color;

import top.zelius.ui.clickgui.tempu.impl.api.Theme;
import top.zelius.utils.client.ColorUtil;

/** Color strategies for the module list. */
public enum HudColorScheme {

	STATIC("Static", (y, hue, saturation) -> Color.getHSBColor(hue, saturation, 1f).getRGB()),
	SLINKY("Slinky", (y, hue, saturation) -> ColorUtil
			.reverseGradientDraw(new Color(255, 165, 128), new Color(255, 0, 255), y).getRGB()),
	ASTOLFO("Astolfo", (y, hue, saturation) -> ColorUtil
			.reverseGradientDraw(new Color(243, 145, 216), new Color(152, 165, 243), new Color(64, 224, 208), y)
			.getRGB()),
	PRIMAVERA("Primavera", (y, hue, saturation) -> ColorUtil
			.reverseGradientDraw(new Color(0, 206, 209), new Color(255, 255, 224), new Color(211, 211, 211), y)
			.getRGB()),
	OCEAN("Ocean", (y, hue, saturation) -> ColorUtil
			.reverseGradientDraw(new Color(0, 0, 128), new Color(0, 255, 255), new Color(173, 216, 230), y).getRGB()),
	THEME("Theme", (y, hue, saturation) -> Theme.getMainColor().getRGB());

	@FunctionalInterface
	private interface ColorFunction {
		int rgb(int y, float hue, float saturation);
	}

	private final String displayName;
	private final ColorFunction function;

	HudColorScheme(String displayName, ColorFunction function) {
		this.displayName = displayName;
		this.function = function;
	}

	public String displayName() {
		return displayName;
	}

	/**
	 * @param y          vertical position of the entry (used by gradient schemes)
	 * @param hue        0..1 hue, only used by the static scheme
	 * @param saturation 0..1 saturation, only used by the static scheme
	 */
	public int color(int y, float hue, float saturation) {
		return function.rgb(y, hue, saturation);
	}

	public static String[] displayNames() {
		HudColorScheme[] values = values();
		String[] names = new String[values.length];
		for (int i = 0; i < values.length; i++) {
			names[i] = values[i].displayName;
		}
		return names;
	}

	/** Falls back to {@link #STATIC} for unknown names. */
	public static HudColorScheme fromName(String name) {
		for (HudColorScheme scheme : values()) {
			if (scheme.displayName.equals(name)) {
				return scheme;
			}
		}
		return STATIC;
	}
}
