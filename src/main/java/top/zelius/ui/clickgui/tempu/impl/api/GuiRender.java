package top.zelius.ui.clickgui.tempu.impl.api;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.opengl.GL11;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.GlStateManager;

/**
 * Pequeno renderer 2D autocontenido para el ClickGUI (solo usa GL11 / GlStateManager
 * / FontRenderer de vanilla, no depende de RenderUtil del proyecto).
 */
public final class GuiRender {

	/** Multiplicador global de alpha (animacion de apertura). */
	public static float alphaMul = 1.0F;
	public static int scaleFactor = 2;
	/** Delta de tiempo del frame en segundos. */
	public static float dt = 0.016F;

	private static final int SEG = 8;
	private static final ArrayDeque<int[]> SCISSORS = new ArrayDeque<>();

	private GuiRender() {
	}

	/* ------------------------------------------------------------ math / color */

	public static float clamp(float v, float min, float max) {
		return v < min ? min : (v > max ? max : v);
	}

	public static int clamp(int v, int min, int max) {
		return v < min ? min : (v > max ? max : v);
	}

	public static float approach(float cur, float target, float speed) {
		float diff = target - cur;
		if (Math.abs(diff) < 0.002F) {
			return target;
		}
		return cur + diff * (1.0F - (float) Math.exp(-speed * dt));
	}

	public static int lerp(int c1, int c2, float t) {
		t = clamp(t, 0F, 1F);
		int a = (int) (((c1 >>> 24) & 0xFF) + (((c2 >>> 24) & 0xFF) - ((c1 >>> 24) & 0xFF)) * t);
		int r = (int) (((c1 >> 16) & 0xFF) + (((c2 >> 16) & 0xFF) - ((c1 >> 16) & 0xFF)) * t);
		int g = (int) (((c1 >> 8) & 0xFF) + (((c2 >> 8) & 0xFF) - ((c1 >> 8) & 0xFF)) * t);
		int b = (int) ((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
		return (a << 24) | (r << 16) | (g << 8) | b;
	}

	/** Multiplica el alpha existente del color. */
	public static int alpha(int argb, float mul) {
		int a = (int) (((argb >>> 24) & 0xFF) * mul);
		return (clamp(a, 0, 255) << 24) | (argb & 0xFFFFFF);
	}

	/** Sustituye el alpha del color (0-255). */
	public static int withAlpha(int rgb, int a) {
		return (clamp(a, 0, 255) << 24) | (rgb & 0xFFFFFF);
	}

	public static boolean inside(int mx, int my, int x, int y, int w, int h) {
		return mx >= x && mx < x + w && my >= y && my < y + h;
	}

	public static double round(double v, int places) {
		if (places < 0) {
			return 0.0D;
		}
		return new BigDecimal(v).setScale(places, RoundingMode.HALF_UP).doubleValue();
	}

	public static String fmt(double v) {
		return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
	}

	/* ------------------------------------------------------------ gl state */

	private static void begin() {
		// Las formas redondeadas (triangle fan / strip) tienen el sentido de giro contrario al de
		// los rects (quads). Si algun modulo/mixin deja GL_CULL_FACE activo, esas formas (fondo de la
		// ventana, tarjetas, barras de los sliders, perillas) desaparecen. Se fuerza un estado 2D
		// limpio, tanto en la cache de GlStateManager como directamente en GL (por si la cache esta
		// desincronizada por llamadas GL11 crudas de otros modulos).
		GlStateManager.disableCull();
		GlStateManager.disableLighting();
		GlStateManager.disableDepth();
		GlStateManager.disableAlpha();
		GL11.glDisable(GL11.GL_CULL_FACE);
		GL11.glDisable(GL11.GL_LIGHTING);
		GL11.glDisable(GL11.GL_DEPTH_TEST);
		GL11.glDisable(GL11.GL_ALPHA_TEST);
		GL11.glDisable(GL11.GL_TEXTURE_2D);
		GlStateManager.enableBlend();
		GlStateManager.disableTexture2D();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
	}

	private static void end() {
		GL11.glEnable(GL11.GL_TEXTURE_2D);
		GlStateManager.enableTexture2D();
		GlStateManager.enableAlpha();
		// fuerza que la cache de GlStateManager quede sincronizada con GL
		GlStateManager.color(0F, 0F, 0F, 0F);
		GlStateManager.color(1F, 1F, 1F, 1F);
	}

	private static void setColor(int argb) {
		float a = ((argb >>> 24) & 0xFF) / 255F * alphaMul;
		float r = ((argb >> 16) & 0xFF) / 255F;
		float g = ((argb >> 8) & 0xFF) / 255F;
		float b = (argb & 0xFF) / 255F;
		GlStateManager.color(r, g, b, a);
	}

	private static void vertexColor(int argb) {
		float a = ((argb >>> 24) & 0xFF) / 255F * alphaMul;
		float r = ((argb >> 16) & 0xFF) / 255F;
		float g = ((argb >> 8) & 0xFF) / 255F;
		float b = (argb & 0xFF) / 255F;
		GL11.glColor4f(r, g, b, a);
	}

	/* ------------------------------------------------------------ shapes */

	public static void rect(float x, float y, float w, float h, int color) {
		if (w <= 0 || h <= 0) {
			return;
		}
		begin();
		setColor(color);
		GL11.glBegin(GL11.GL_QUADS);
		GL11.glVertex2f(x, y + h);
		GL11.glVertex2f(x + w, y + h);
		GL11.glVertex2f(x + w, y);
		GL11.glVertex2f(x, y);
		GL11.glEnd();
		end();
	}

	public static void roundedRect(float x, float y, float w, float h, float r, int color) {
		roundedRect(x, y, w, h, r, r, r, r, color);
	}

	public static void roundedRect(float x, float y, float w, float h, float tl, float tr, float br, float bl,
			int color) {
		if (w <= 0 || h <= 0) {
			return;
		}
		float[] p = path(x, y, w, h, tl, tr, br, bl);
		begin();
		setColor(color);
		GL11.glBegin(GL11.GL_TRIANGLE_FAN);
		GL11.glVertex2f(x + w / 2F, y + h / 2F);
		for (int i = 0; i < p.length; i += 2) {
			GL11.glVertex2f(p[i], p[i + 1]);
		}
		GL11.glVertex2f(p[0], p[1]);
		GL11.glEnd();
		end();
	}

	public static void roundedOutline(float x, float y, float w, float h, float r, float t, int color) {
		if (w <= 2 * t || h <= 2 * t) {
			return;
		}
		float[] o = path(x, y, w, h, r, r, r, r);
		float ri = Math.max(0F, r - t);
		float[] in = path(x + t, y + t, w - 2 * t, h - 2 * t, ri, ri, ri, ri);
		begin();
		setColor(color);
		GL11.glBegin(GL11.GL_TRIANGLE_STRIP);
		for (int i = 0; i < o.length; i += 2) {
			GL11.glVertex2f(o[i], o[i + 1]);
			GL11.glVertex2f(in[i], in[i + 1]);
		}
		GL11.glVertex2f(o[0], o[1]);
		GL11.glVertex2f(in[0], in[1]);
		GL11.glEnd();
		end();
	}

	public static void circle(float cx, float cy, float r, int color) {
		roundedRect(cx - r, cy - r, r * 2F, r * 2F, r, color);
	}

	public static void gradientV(float x, float y, float w, float h, int top, int bottom) {
		if (w <= 0 || h <= 0) {
			return;
		}
		begin();
		GlStateManager.shadeModel(7425);
		GL11.glBegin(GL11.GL_QUADS);
		vertexColor(top);
		GL11.glVertex2f(x + w, y);
		GL11.glVertex2f(x, y);
		vertexColor(bottom);
		GL11.glVertex2f(x, y + h);
		GL11.glVertex2f(x + w, y + h);
		GL11.glEnd();
		GlStateManager.shadeModel(7424);
		end();
	}

	public static void gradientH(float x, float y, float w, float h, int left, int right) {
		if (w <= 0 || h <= 0) {
			return;
		}
		begin();
		GlStateManager.shadeModel(7425);
		GL11.glBegin(GL11.GL_QUADS);
		vertexColor(left);
		GL11.glVertex2f(x, y + h);
		GL11.glVertex2f(x, y);
		vertexColor(right);
		GL11.glVertex2f(x + w, y);
		GL11.glVertex2f(x + w, y + h);
		GL11.glEnd();
		GlStateManager.shadeModel(7424);
		end();
	}

	public static void line(float x1, float y1, float x2, float y2, float width, int color) {
		begin();
		setColor(color);
		GL11.glEnable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(width * scaleFactor);
		GL11.glBegin(GL11.GL_LINES);
		GL11.glVertex2f(x1, y1);
		GL11.glVertex2f(x2, y2);
		GL11.glEnd();
		GL11.glDisable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(1F);
		end();
	}

	/** Chevron ">" rotado {@code deg} grados (0 = derecha, 90 = abajo, 180 = izquierda). */
	public static void chevron(float cx, float cy, float size, float deg, float width, int color) {
		double rad = Math.toRadians(deg);
		float cos = (float) Math.cos(rad);
		float sin = (float) Math.sin(rad);
		float[] px = { -size * 0.5F, size * 0.5F, -size * 0.5F };
		float[] py = { -size, 0F, size };
		begin();
		setColor(color);
		GL11.glEnable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(width * scaleFactor);
		GL11.glBegin(GL11.GL_LINE_STRIP);
		for (int i = 0; i < 3; i++) {
			GL11.glVertex2f(cx + px[i] * cos - py[i] * sin, cy + px[i] * sin + py[i] * cos);
		}
		GL11.glEnd();
		GL11.glDisable(GL11.GL_LINE_SMOOTH);
		GL11.glLineWidth(1F);
		end();
	}

	/** Interruptor tipo "switch" animado (anim 0..1). */
	public static void toggle(float x, float y, float w, float h, float anim) {
		int track = lerp(Theme.OFF_TRACK, Theme.accent(), anim);
		roundedRect(x, y, w, h, h / 2F, track);
		float kr = (h - 4F) / 2F;
		float kx = x + 2F + kr + (w - 4F - kr * 2F) * anim;
		circle(kx, y + h / 2F, kr, lerp(Theme.OFF_KNOB, 0xFFFFFFFF, anim));
	}

	private static float[] path(float x, float y, float w, float h, float tl, float tr, float br, float bl) {
		float m = Math.min(w, h) / 2F;
		tl = Math.max(0F, Math.min(tl, m));
		tr = Math.max(0F, Math.min(tr, m));
		br = Math.max(0F, Math.min(br, m));
		bl = Math.max(0F, Math.min(bl, m));
		float[] p = new float[(SEG + 1) * 4 * 2];
		int i = 0;
		i = arc(p, i, x + tl, y + tl, tl, 180F);
		i = arc(p, i, x + w - tr, y + tr, tr, 270F);
		i = arc(p, i, x + w - br, y + h - br, br, 0F);
		arc(p, i, x + bl, y + h - bl, bl, 90F);
		return p;
	}

	private static int arc(float[] p, int i, float cx, float cy, float r, float startDeg) {
		for (int s = 0; s <= SEG; s++) {
			double a = Math.toRadians(startDeg + 90.0D * s / SEG);
			p[i++] = cx + (float) Math.cos(a) * r;
			p[i++] = cy + (float) Math.sin(a) * r;
		}
		return i;
	}

	/* ------------------------------------------------------------ scissor */

	public static void pushScissor(int x, int y, int w, int h) {
		int[] r = new int[] { x, y, x + w, y + h };
		int[] top = SCISSORS.peek();
		if (top != null) {
			r[0] = Math.max(r[0], top[0]);
			r[1] = Math.max(r[1], top[1]);
			r[2] = Math.min(r[2], top[2]);
			r[3] = Math.min(r[3], top[3]);
		}
		if (r[2] < r[0]) {
			r[2] = r[0];
		}
		if (r[3] < r[1]) {
			r[3] = r[1];
		}
		SCISSORS.push(r);
		applyScissor(r);
	}

	public static void popScissor() {
		if (SCISSORS.isEmpty()) {
			return;
		}
		SCISSORS.pop();
		int[] top = SCISSORS.peek();
		if (top == null) {
			GL11.glDisable(GL11.GL_SCISSOR_TEST);
		} else {
			applyScissor(top);
		}
	}

	public static void clearScissors() {
		SCISSORS.clear();
		GL11.glDisable(GL11.GL_SCISSOR_TEST);
	}

	private static void applyScissor(int[] r) {
		Minecraft mc = Minecraft.getMinecraft();
		int sx = r[0] * scaleFactor;
		int sy = mc.displayHeight - r[3] * scaleFactor;
		int sw = (r[2] - r[0]) * scaleFactor;
		int sh = (r[3] - r[1]) * scaleFactor;
		GL11.glEnable(GL11.GL_SCISSOR_TEST);
		GL11.glScissor(Math.max(0, sx), Math.max(0, sy), Math.max(0, sw), Math.max(0, sh));
	}

	/* ------------------------------------------------------------ text */

	private static FontRenderer font() {
		return Minecraft.getMinecraft().fontRendererObj;
	}

	public static int textWidth(String s) {
		return (int) font().getStringWidth(s);
	}

	public static void text(String s, float x, float y, int color) {
		int c = alpha(color, alphaMul);
		if (((c >>> 24) & 0xFF) < 8) {
			return;
		}
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
		font().drawString(s, x, y, c, false);
	}

	public static void textRight(String s, float rightX, float y, int color) {
		text(s, rightX - textWidth(s), y, color);
	}

	public static void textCentered(String s, float cx, float y, int color) {
		text(s, cx - textWidth(s) / 2F, y, color);
	}

	/** Recorta con "..." si no cabe. */
	public static String trim(String s, int maxW) {
		if (s == null) {
			return "";
		}
		if (textWidth(s) <= maxW) {
			return s;
		}
		String dots = "...";
		int dw = textWidth(dots);
		int end = s.length();
		while (end > 0 && textWidth(s.substring(0, end)) + dw > maxW) {
			end--;
		}
		return s.substring(0, end) + dots;
	}

	/** Se queda con el final del texto (para el cuadro de busqueda). */
	public static String tail(String s, int maxW) {
		while (!s.isEmpty() && textWidth(s) > maxW) {
			s = s.substring(1);
		}
		return s;
	}

	public static List<String> wrap(String text, int maxW) {
		List<String> lines = new ArrayList<>();
		if (text == null || text.isEmpty()) {
			lines.add("");
			return lines;
		}
		String cur = "";
		for (String word : text.split(" ")) {
			String test = cur.isEmpty() ? word : cur + " " + word;
			if (!cur.isEmpty() && textWidth(test) > maxW) {
				lines.add(cur);
				cur = word;
			} else {
				cur = test;
			}
		}
		if (!cur.isEmpty()) {
			lines.add(cur);
		}
		return lines;
	}
}
