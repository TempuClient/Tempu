package top.zelius.module.impl.visuals.hud;

import top.zelius.utils.font.FontRenderer;
import top.zelius.utils.font.FontUtil;
import net.minecraft.client.Minecraft;

/** Fonts the module list can be drawn with. */
public enum HudFont {

	MINECRAFT("Minecraft") {
		@Override
		public int width(String text) {
			return Minecraft.getMinecraft().fontRendererObj.getStringWidth(text);
		}

		@Override
		public void draw(String text, float x, float y, int color) {
			Minecraft.getMinecraft().fontRendererObj.drawStringWithShadow(text, x, y, color);
		}
	},
	MONTSERRAT("Montserrat") {
		@Override
		public int width(String text) {
			return widthOf(FontUtil.montserrat, text);
		}

		@Override
		public void draw(String text, float x, float y, int color) {
			FontUtil.montserrat.drawStringWithShadow(text, x, y, color);
		}
	},
	ROBOTO("Roboto") {
		@Override
		public int width(String text) {
			return widthOf(FontUtil.roboto, text);
		}

		@Override
		public void draw(String text, float x, float y, int color) {
			FontUtil.roboto.drawStringWithShadow(text, x, y, color);
		}
	};

	private final String displayName;

	HudFont(String displayName) {
		this.displayName = displayName;
	}

	public String displayName() {
		return displayName;
	}

	public abstract int width(String text);

	public abstract void draw(String text, float x, float y, int color);

	public static String[] displayNames() {
		HudFont[] values = values();
		String[] names = new String[values.length];
		for (int i = 0; i < values.length; i++) {
			names[i] = values[i].displayName;
		}
		return names;
	}

	/** Falls back to {@link #MINECRAFT} for unknown names. */
	public static HudFont fromName(String name) {
		for (HudFont font : values()) {
			if (font.displayName.equals(name)) {
				return font;
			}
		}
		return MINECRAFT;
	}

	private static int widthOf(FontRenderer renderer, String text) {
		return (int) renderer.getStringWidth(text);
	}
}
