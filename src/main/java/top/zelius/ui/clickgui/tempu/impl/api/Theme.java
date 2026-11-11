package top.zelius.ui.clickgui.tempu.impl.api;

import java.awt.Color;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import top.zelius.Tempu;
import top.zelius.module.impl.visuals.ClickGui;
import top.zelius.utils.client.ColorUtil;

/**
 * Paleta negro + azul del ClickGUI de Tempu.
 * {@link #getMainColor()} lo usan HUD, ESP y otros modulos como color del cliente.
 */
public final class Theme {

	/* ---- paleta fija del ClickGUI ---- */
	public static final int BG = 0xFF090B10;
	public static final int SIDEBAR = 0xFF0C0F16;
	public static final int LINE = 0xFF171C27;
	public static final int ROW = 0xFF10131B;
	public static final int ROW_HOVER = 0xFF151A26;
	public static final int ROW_ON = 0xFF0F1B36;
	public static final int FIELD = 0xFF0D1018;
	public static final int TRACK = 0xFF1A2030;
	public static final int TEXT = 0xFFE6EAF2;
	public static final int TEXT_DIM = 0xFF9AA4B8;
	public static final int TEXT_MUTED = 0xFF566076;
	public static final int OFF_TRACK = 0xFF1C2233;
	public static final int OFF_KNOB = 0xFF6B768C;

	private static final Color ACCENT_A = new Color(37, 99, 235);
	private static final Color ACCENT_B = new Color(88, 166, 255);

	private static int accent = 0xFF2563EB;

	private static final Map<String, Supplier<Color>> colorMap = new HashMap<>();

	static {
		initializeColorMap();
	}

	private Theme() {
	}

	private static void initializeColorMap() {
		// Lilith y Cantina eran rojos; ahora son azul/negro (se mantienen los nombres
		// para que el modo guardado en ClickGui siga siendo valido).
		colorMap.put("Lilith", () -> ColorUtil.reverseGradientDraw(new Color(20, 40, 110), new Color(59, 130, 246), new Color(20, 40, 110), 5));
		colorMap.put("Rainbow", () -> Color.getHSBColor((float) (System.currentTimeMillis() % 15000) / 15000, 1.0F, 1.0F));
		colorMap.put("Pastel", () -> ColorUtil.reverseGradientDraw(new Color(255, 190, 190), new Color(255, 190, 255), 2));
		colorMap.put("Memories", () -> ColorUtil.reverseGradientDraw(new Color(255, 0, 255), new Color(255, 255, 0), new Color(255, 0, 158), 2));
		colorMap.put("Cantina", () -> ColorUtil.gradientDraw(new Color(30, 64, 175), new Color(56, 189, 248), 7));
	}

	/** Se llama una vez por frame desde el ClickGUI: acento azul con un respiro suave. */
	public static void tick() {
		double t = (System.currentTimeMillis() % 6000L) / 6000.0D * Math.PI * 2.0D;
		float f = (float) (Math.sin(t) * 0.5D + 0.5D);
		accent = GuiRender.lerp(ACCENT_A.getRGB() | 0xFF000000, ACCENT_B.getRGB() | 0xFF000000, f * 0.6F);
	}

	/** Azul de acento (ARGB opaco). */
	public static int accent() {
		return accent;
	}

	/** Azul de acento con alpha 0-255. */
	public static int accent(int alpha) {
		return GuiRender.withAlpha(accent, alpha);
	}

	public static Color getMainColor() {
		ClickGui clickgui = (ClickGui) Tempu.instance.getModuleManager().getModule(ClickGui.class);
		if (clickgui == null) {
			return new Color(accent);
		}
		return Optional.ofNullable(colorMap.get(clickgui.clientTheme.getMode()))
				.map(Supplier::get)
				.orElseGet(() -> createHSBColor(clickgui));
	}

	private static Color createHSBColor(ClickGui clickgui) {
		float hue = (clickgui.clickGuiColor.getInputToFloat() % 360) / 360.0f;
		float saturation = clickgui.saturation.getInputToFloat();
		return Color.getHSBColor(hue, saturation, 1.0F);
	}
}
