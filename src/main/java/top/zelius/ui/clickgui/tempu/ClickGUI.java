package top.zelius.ui.clickgui.tempu;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import top.zelius.Tempu;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.visuals.ClickGui;
import top.zelius.ui.clickgui.tempu.impl.CategoryComp;
import top.zelius.ui.clickgui.tempu.impl.ModuleComp;
import top.zelius.ui.clickgui.tempu.impl.api.GuiRender;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ChatAllowedCharacters;

/**
 * ClickGUI de Tempu: una sola ventana (negro + azul) con buscador, pestanas de
 * categoria a la izquierda y lista de modulos con ajustes desplegables.
 */
public class ClickGUI extends GuiScreen {

	private static final int MAX_W = 480;
	private static final int MAX_H = 320;
	private static final int HEADER_H = 38;
	private static final int SIDEBAR_W = 104;
	private static final int ROW_GAP = 4;
	private static final int PAD = 10;
	private static final int TITLE_H = 26;
	private static final int SEARCH_MAX = 24;

	// posicion / categoria seleccionada: se guardan en HudConfig y se restauran al iniciar el juego
	private int winX = Integer.MIN_VALUE;
	private int winY = 0;
	private int selected = 0;

	private final ArrayList<CategoryComp> categoryList = new ArrayList<>();
	private final List<ModuleComp> results = new ArrayList<>();

	private String query = "";
	private boolean dragging = false;
	private int dragOffX;
	private int dragOffY;
	private int winW;
	private int winH;

	private float scroll;
	private float scrollTarget;
	private int contentHeight;
	private float openAnim = 0F;
	private float pillY = -1F;
	private float pillAlpha = 1F;
	private long lastFrame = System.nanoTime();

	public ClickGUI() {
		for (Category category : Category.values()) {
			categoryList.add(new CategoryComp(category));
		}
	}

	public ArrayList<CategoryComp> getCategoryList() {
		return categoryList;
	}

	public int getWinX() {
		return winX;
	}

	public int getWinY() {
		return winY;
	}

	public int getSelected() {
		return selected;
	}

	/** Restaura la posicion de la ventana y la pestana guardadas (HudConfig). */
	public void restoreState(int x, int y, int tab) {
		winX = x;
		winY = y;
		selected = GuiRender.clamp(tab, 0, Math.max(0, categoryList.size() - 1));
	}

	/* ------------------------------------------------------------ lifecycle */

	@Override
	public void initGui() {
		super.initGui();
		Keyboard.enableRepeatEvents(true);
		lastFrame = System.nanoTime();
		updateBounds();
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
		dragging = false;
		openAnim = 0F;
		query = "";
		results.clear();
		scroll = 0F;
		scrollTarget = 0F;

		ClickGui cg = (ClickGui) Tempu.instance.getModuleManager().getModule(ClickGui.class);
		if (cg != null && cg.isEnabled()) {
			cg.disable();
		}
		// ajustes cambiados en el menu + posicion de la ventana
		Tempu.instance.saveAll();
	}

	@Override
	public boolean doesGuiPauseGame() {
		return false;
	}

	/* ------------------------------------------------------------ geometry */

	private void updateBounds() {
		winW = Math.min(MAX_W, width - 16);
		winH = Math.min(MAX_H, height - 16);
		if (winX == Integer.MIN_VALUE) {
			winX = (width - winW) / 2;
			winY = (height - winH) / 2;
		}
		winX = GuiRender.clamp(winX, 0, Math.max(0, width - winW));
		winY = GuiRender.clamp(winY, 0, Math.max(0, height - winH));
	}

	private int viewTop() {
		return winY + HEADER_H + TITLE_H + 4;
	}

	private int viewBottom() {
		return winY + winH - 10;
	}

	private int tabHeight() {
		int n = Math.max(1, categoryList.size());
		int avail = winH - HEADER_H - 10 - 44;
		return GuiRender.clamp(avail / n - 3, 18, 24);
	}

	private int tabY(int i) {
		return winY + HEADER_H + 10 + i * (tabHeight() + 3);
	}

	private int searchW() {
		return Math.min(190, winW - 150);
	}

	private int searchX() {
		return winX + winW - 12 - searchW();
	}

	private int searchY() {
		return winY + (HEADER_H - 20) / 2;
	}

	private boolean inSearch(int mx, int my) {
		return GuiRender.inside(mx, my, searchX(), searchY(), searchW(), 20);
	}

	private boolean inViewport(int mx, int my) {
		return mx >= winX + SIDEBAR_W + 1 && mx < winX + winW && my >= viewTop() && my < viewBottom();
	}

	/* ------------------------------------------------------------ search */

	private List<ModuleComp> currentList() {
		if (!query.isEmpty()) {
			return results;
		}
		if (categoryList.isEmpty()) {
			return Collections.emptyList();
		}
		selected = GuiRender.clamp(selected, 0, categoryList.size() - 1);
		return categoryList.get(selected).getModules();
	}

	private void setQuery(String q) {
		query = q;
		scroll = 0F;
		scrollTarget = 0F;
		refreshResults();
	}

	private static String norm(String s) {
		return s.toLowerCase().replace(" ", "");
	}

	/** Prefijo > contiene > subsecuencia ("kb" encuentra "KillBlock"). -1 = no coincide. */
	private static int score(String name, String q) {
		if (name.equals(q)) {
			return 1000;
		}
		if (name.startsWith(q)) {
			return 800 - name.length();
		}
		int idx = name.indexOf(q);
		if (idx >= 0) {
			return 600 - idx * 5 - name.length();
		}
		int qi = 0;
		int last = -1;
		int gaps = 0;
		for (int i = 0; i < name.length() && qi < q.length(); i++) {
			if (name.charAt(i) == q.charAt(qi)) {
				if (last >= 0 && i - last > 1) {
					gaps += i - last - 1;
				}
				last = i;
				qi++;
			}
		}
		if (qi == q.length()) {
			return Math.max(1, 300 - gaps * 4 - name.length());
		}
		return -1;
	}

	private static class Hit {
		final ModuleComp module;
		final int score;

		Hit(ModuleComp module, int score) {
			this.module = module;
			this.score = score;
		}
	}

	private void refreshResults() {
		results.clear();
		String q = norm(query);
		if (q.isEmpty()) {
			return;
		}
		List<Hit> hits = new ArrayList<>();
		for (CategoryComp c : categoryList) {
			for (ModuleComp m : c.getModules()) {
				int s = score(norm(m.getName()), q);
				if (s >= 0) {
					hits.add(new Hit(m, s));
				}
			}
		}
		hits.sort((a, b) -> a.score != b.score ? Integer.compare(b.score, a.score)
				: a.module.getName().compareToIgnoreCase(b.module.getName()));
		for (Hit h : hits) {
			results.add(h.module);
		}
	}

	/* ------------------------------------------------------------ drawing */

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		long now = System.nanoTime();
		GuiRender.dt = GuiRender.clamp((now - lastFrame) / 1.0E9F, 0.001F, 0.05F);
		lastFrame = now;

		ScaledResolution sr = new ScaledResolution(mc);
		GuiRender.scaleFactor = sr.getScaleFactor();
		Theme.tick();
		openAnim = GuiRender.approach(openAnim, 1F, 14F);
		GuiRender.alphaMul = openAnim;
		GuiRender.clearScissors();

		try {
			updateBounds();
			if (dragging) {
				if (Mouse.isButtonDown(0)) {
					winX = mouseX - dragOffX;
					winY = mouseY - dragOffY;
					updateBounds();
				} else {
					dragging = false;
				}
			}

			drawWindow(mouseX, mouseY);
		} finally {
			GuiRender.clearScissors();
			GuiRender.alphaMul = 1F;
			GlStateManager.enableTexture2D();
			GlStateManager.color(1F, 1F, 1F, 1F);
		}
	}

	private void drawWindow(int mouseX, int mouseY) {
		final int x0 = winX;
		final int y0 = winY;
		final int w = winW;
		final int h = winH;
		final boolean searching = !query.isEmpty();

		// borde + fondo solido de la ventana (opaco, sin fundido); fuera de ella no se dibuja nada
		float fade = GuiRender.alphaMul;
		GuiRender.alphaMul = 1F;
		GuiRender.roundedRect(x0 - 1, y0 - 1, w + 2, h + 2, 9, GuiRender.lerp(Theme.LINE, Theme.accent(), 0.45F));
		GuiRender.roundedRect(x0, y0, w, h, 8, Theme.BG);
		GuiRender.alphaMul = fade;

		// ---------------- header ----------------
		GuiRender.gradientH(x0 + 12, y0, (w - 24) / 2F, 1, Theme.accent(0), Theme.accent(0xB0));
		GuiRender.gradientH(x0 + 12 + (w - 24) / 2F, y0, (w - 24) / 2F, 1, Theme.accent(0xB0), Theme.accent(0));
		GuiRender.rect(x0, y0 + HEADER_H, w, 1, Theme.LINE);

		GuiRender.roundedRect(x0 + 14, y0 + 11, 16, 16, 5, Theme.accent());
		GuiRender.textCentered("\u00a7lT", x0 + 22, y0 + 15, 0xFFFFFFFF);
		GuiRender.text("\u00a7lTempu", x0 + 38, y0 + 15, Theme.TEXT);

		drawSearch(mouseX, mouseY);

		// ---------------- sidebar ----------------
		GuiRender.roundedRect(x0, y0 + HEADER_H + 1, SIDEBAR_W, h - HEADER_H - 1, 0, 0, 0, 8, Theme.SIDEBAR);
		GuiRender.rect(x0 + SIDEBAR_W, y0 + HEADER_H + 1, 1, h - HEADER_H - 1, Theme.LINE);
		drawTabs(mouseX, mouseY, searching);

		// ---------------- contenido ----------------
		List<ModuleComp> list = currentList();
		int cx = x0 + SIDEBAR_W + 1 + PAD;
		int cw = w - SIDEBAR_W - 1 - PAD * 2 - 4;

		String title;
		String count;
		if (searching) {
			title = "Search";
			count = results.size() + (results.size() == 1 ? " result" : " results");
		} else {
			title = categoryList.isEmpty() ? "" : String.valueOf(categoryList.get(selected).getCategory().getName());
			count = list.size() + (list.size() == 1 ? " module" : " modules");
		}
		GuiRender.text("\u00a7l" + title, cx, y0 + HEADER_H + 10, Theme.TEXT);
		GuiRender.textRight(count, cx + cw, y0 + HEADER_H + 10, Theme.TEXT_MUTED);

		int viewTop = viewTop();
		int viewBottom = viewBottom();
		int viewH = viewBottom - viewTop;

		// scroll suave
		float maxScroll = Math.max(0, contentHeight - viewH);
		scrollTarget = GuiRender.clamp(scrollTarget, 0F, maxScroll);
		scroll = GuiRender.approach(scroll, scrollTarget, 16F);
		scroll = GuiRender.clamp(scroll, 0F, maxScroll);

		boolean mouseInView = !dragging && inViewport(mouseX, mouseY);

		GuiRender.pushScissor(x0 + SIDEBAR_W + 1, viewTop, w - SIDEBAR_W - 1, viewH);
		int cy = viewTop - Math.round(scroll);
		int total = 0;
		for (ModuleComp m : list) {
			m.setShowTag(searching);
			m.setHoverAllowed(mouseInView);
			m.layout(cx, cy, cw);
			m.updateComponent(mouseX, mouseY);
			int mh = m.getHeight();
			if (cy + mh >= viewTop && cy <= viewBottom) {
				m.renderComponent();
			}
			cy += mh + ROW_GAP;
			total += mh + ROW_GAP;
		}
		contentHeight = Math.max(0, total - ROW_GAP);

		if (list.isEmpty()) {
			String msg = searching ? "No modules found" : "No modules";
			GuiRender.textCentered(msg, cx + cw / 2F, viewTop + viewH / 2F - 10, Theme.TEXT_DIM);
			if (searching) {
				GuiRender.textCentered("Try a different name", cx + cw / 2F, viewTop + viewH / 2F + 2, Theme.TEXT_MUTED);
			}
		}

		// difuminado en los bordes + scrollbar
		if (scroll > 0.5F) {
			GuiRender.gradientV(x0 + SIDEBAR_W + 1, viewTop, w - SIDEBAR_W - 1, 8, Theme.BG, GuiRender.withAlpha(Theme.BG, 0));
		}
		if (scroll < maxScroll - 0.5F) {
			GuiRender.gradientV(x0 + SIDEBAR_W + 1, viewBottom - 8, w - SIDEBAR_W - 1, 8, GuiRender.withAlpha(Theme.BG, 0), Theme.BG);
		}
		if (maxScroll > 0F) {
			float thumbH = Math.max(18F, (float) viewH * viewH / contentHeight);
			float thumbY = viewTop + (viewH - thumbH) * (scroll / maxScroll);
			GuiRender.roundedRect(x0 + w - 7, viewTop, 3, viewH, 1.5F, 0x10FFFFFF);
			GuiRender.roundedRect(x0 + w - 7, thumbY, 3, thumbH, 1.5F, Theme.accent(0xB0));
		}
		GuiRender.popScissor();
	}

	private void drawSearch(int mouseX, int mouseY) {
		int sx = searchX();
		int sy = searchY();
		int sw = searchW();
		boolean has = !query.isEmpty();

		GuiRender.roundedRect(sx - 1, sy - 1, sw + 2, 22, 6,
				GuiRender.lerp(Theme.LINE, Theme.accent(), has ? 0.8F : 0.5F));
		GuiRender.roundedRect(sx, sy, sw, 20, 5, Theme.FIELD);

		// lupa
		int col = has ? Theme.accent() : Theme.TEXT_MUTED;
		float mx = sx + 11;
		float my = sy + 9;
		GuiRender.circle(mx, my, 4F, col);
		GuiRender.circle(mx, my, 2.6F, Theme.FIELD);
		GuiRender.line(mx + 2.8F, my + 2.8F, mx + 6F, my + 6F, 1.2F, col);

		int tx = sx + 22;
		int maxW = sw - 22 - 22;
		int caretX = tx;
		if (has) {
			String shown = GuiRender.tail(query, maxW);
			GuiRender.text(shown, tx, sy + 6, Theme.TEXT);
			caretX = tx + GuiRender.textWidth(shown) + 1;
		} else {
			GuiRender.text("Search modules...", tx + 2, sy + 6, Theme.TEXT_MUTED);
		}
		if ((System.currentTimeMillis() / 500L) % 2L == 0L) {
			GuiRender.rect(caretX, sy + 5, 1, 10, Theme.accent());
		}

		if (has) {
			boolean hov = GuiRender.inside(mouseX, mouseY, sx + sw - 22, sy, 22, 20);
			float cx = sx + sw - 11;
			float cy = sy + 10;
			int xc = hov ? Theme.TEXT : Theme.TEXT_MUTED;
			GuiRender.line(cx - 3, cy - 3, cx + 3, cy + 3, 1.2F, xc);
			GuiRender.line(cx - 3, cy + 3, cx + 3, cy - 3, 1.2F, xc);
		}
	}

	private void drawTabs(int mouseX, int mouseY, boolean searching) {
		int tx = winX + 8;
		int tw = SIDEBAR_W - 16;
		int th = tabHeight();

		if (!categoryList.isEmpty()) {
			float target = tabY(selected);
			pillY = pillY < 0F ? target : GuiRender.approach(pillY, target, 18F);
		}
		pillAlpha = GuiRender.approach(pillAlpha, searching ? 0F : 1F, 14F);
		if (pillAlpha > 0.01F && pillY >= 0F) {
			GuiRender.roundedRect(tx, pillY, tw, th, 6, GuiRender.alpha(Theme.accent(), 0.17F * pillAlpha));
			GuiRender.roundedRect(tx, pillY + th * 0.25F, 3, th * 0.5F, 1.5F, GuiRender.alpha(Theme.accent(), pillAlpha));
		}

		int enabled = 0;
		int totalMods = 0;
		for (int i = 0; i < categoryList.size(); i++) {
			CategoryComp c = categoryList.get(i);
			int ty = tabY(i);
			boolean sel = i == selected && !searching;
			boolean hov = !dragging && GuiRender.inside(mouseX, mouseY, tx, ty, tw, th);

			if (hov && !sel) {
				GuiRender.roundedRect(tx, ty, tw, th, 6, 0x0CFFFFFF);
			}
			int dot = sel ? Theme.accent() : (hov ? 0xFF4A556B : 0xFF2A3245);
			GuiRender.circle(tx + 11, ty + th / 2F, 2.5F, dot);

			int ly = ty + (th - 8) / 2;
			GuiRender.text(String.valueOf(c.getCategory().getName()), tx + 21, ly,
					(sel || hov) ? Theme.TEXT : Theme.TEXT_DIM);
			GuiRender.textRight(String.valueOf(c.getModules().size()), tx + tw - 8, ly, Theme.TEXT_MUTED);

			for (ModuleComp m : c.getModules()) {
				totalMods++;
				if (m.mod.isEnabled()) {
					enabled++;
				}
			}
		}

		int fy = winY + winH - 34;
		String en = String.valueOf(enabled);
		GuiRender.text(en, winX + 14, fy, Theme.accent());
		GuiRender.text(" / " + totalMods + " enabled", winX + 14 + GuiRender.textWidth(en), fy, Theme.TEXT_MUTED);
		GuiRender.text("ESC  close", winX + 14, fy + 12, 0xFF3C4558);
	}

	/* ------------------------------------------------------------ input */

	@Override
	public void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		if (!GuiRender.inside(mouseX, mouseY, winX, winY, winW, winH)) {
			super.mouseClicked(mouseX, mouseY, mouseButton);
			return;
		}

		// header: buscador (limpiar) o arrastrar ventana
		if (mouseY < winY + HEADER_H) {
			if (mouseButton == 0) {
				if (inSearch(mouseX, mouseY)) {
					if (!query.isEmpty() && mouseX >= searchX() + searchW() - 22) {
						setQuery("");
					}
				} else {
					dragging = true;
					dragOffX = mouseX - winX;
					dragOffY = mouseY - winY;
				}
			}
			return;
		}

		// sidebar: categorias
		if (mouseX < winX + SIDEBAR_W + 1) {
			if (mouseButton == 0) {
				int tx = winX + 8;
				int tw = SIDEBAR_W - 16;
				for (int i = 0; i < categoryList.size(); i++) {
					if (GuiRender.inside(mouseX, mouseY, tx, tabY(i), tw, tabHeight())) {
						selected = i;
						setQuery("");
						break;
					}
				}
			}
			return;
		}

		// contenido
		if (inViewport(mouseX, mouseY)) {
			for (ModuleComp m : currentList()) {
				m.mouseClicked(mouseX, mouseY, mouseButton);
			}
		}
	}

	@Override
	public void mouseReleased(int mouseX, int mouseY, int state) {
		if (state == 0) {
			dragging = false;
		}
		for (CategoryComp c : categoryList) {
			for (ModuleComp m : c.getModules()) {
				m.mouseReleased(mouseX, mouseY, state);
			}
		}

		// guarda tras soltar un slider / mover la ventana / cambiar de pestana
		Tempu.instance.saveAll();

		super.mouseReleased(mouseX, mouseY, state);
	}

	@Override
	public void keyTyped(char t, int k) throws IOException {
		// 1) captura de keybind
		for (CategoryComp c : categoryList) {
			for (ModuleComp m : c.getModules()) {
				if (m.isBinding()) {
					if (k == Keyboard.KEY_ESCAPE) {
						m.cancelBind();
					} else {
						m.keyTyped(t, k);
					}
					return;
				}
			}
		}

		// 2) cerrar / limpiar
		if (k == Keyboard.KEY_ESCAPE) {
			if (!query.isEmpty()) {
				setQuery("");
			} else {
				this.mc.displayGuiScreen(null);
			}
			return;
		}
		if (k == Keyboard.KEY_RSHIFT) {
			this.mc.displayGuiScreen(null);
			return;
		}

		// 3) buscador
		if (k == Keyboard.KEY_BACK) {
			if (isCtrlKeyDown()) {
				setQuery("");
			} else if (!query.isEmpty()) {
				setQuery(query.substring(0, query.length() - 1));
			}
			return;
		}
		if (k == Keyboard.KEY_RETURN || k == Keyboard.KEY_NUMPADENTER) {
			// Enter activa/desactiva el primer resultado
			if (!query.isEmpty() && !results.isEmpty() && results.get(0).mod.canBeEnabled()) {
				results.get(0).mod.toggle();
			}
			return;
		}
		if (isCtrlKeyDown() && k == Keyboard.KEY_V) {
			StringBuilder sb = new StringBuilder(query);
			String clip = getClipboardString();
			if (clip != null) {
				for (char ch : clip.toCharArray()) {
					if (ChatAllowedCharacters.isAllowedCharacter(ch) && sb.length() < SEARCH_MAX) {
						sb.append(ch);
					}
				}
			}
			setQuery(sb.toString());
			return;
		}
		if (ChatAllowedCharacters.isAllowedCharacter(t) && query.length() < SEARCH_MAX) {
			setQuery(query + t);
		}
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int dWheel = Mouse.getEventDWheel();
		if (dWheel != 0) {
			this.mouseScrolled(dWheel);
		}
	}

	public void mouseScrolled(int dWheel) {
		scrollTarget -= Integer.signum(dWheel) * 30;
	}
}
