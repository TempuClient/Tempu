package top.zelius.ui;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.ResourceLocation;
import top.zelius.ui.auth.AccountManager;
import top.zelius.ui.auth.MicrosoftAccount;
import top.zelius.ui.auth.MicrosoftLogin;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;

/**
 * Alt Manager: lista de cuentas guardadas (Microsoft / offline) a la izquierda y acciones a la derecha.
 */
public class AltLoginScreen extends GuiScreen {

	private static final int OK = 0xFF4ADE80, ERR = 0xFFF87171, INFO = Theme.TEXT_DIM;
	private static final int ROW_H = 26;

	private GuiTextField username;
	private final List<Btn> buttons = new ArrayList<>();
	private List<AccountManager.Saved> saved = new ArrayList<>();

	private final AtomicBoolean busy = new AtomicBoolean(false);
	private volatile String status = "";
	private volatile int statusColor = INFO;

	private int selected = -1;
	private int scroll = 0;
	private long lastClick = 0;

	// geometría calculada en initGui
	private int cx, cw, top, bottom, listW, rightX, rightW;

	@Override
	public void initGui() {
		Keyboard.enableRepeatEvents(true);
		cw = Math.min(480, this.width - 40);
		cx = (this.width - cw) / 2;
		top = 52;
		bottom = this.height - 44;
		listW = (int) (cw * 0.58);
		rightX = cx + listW + 12;
		rightW = cx + cw - rightX;

		saved = AccountManager.INSTANCE.getAccounts();
		if (selected >= saved.size()) {
			selected = -1;
		}

		String keep = username != null ? username.getText() : "";
		int y = top;
		buttons.clear();

		buttons.add(new Btn(rightX, y, rightW, 24, "Add Microsoft account", true, this::addMicrosoft));
		y += 24 + 18;

		// campo de usuario offline
		username = new GuiTextField(0, mc.fontRendererObj, rightX, y + 11, rightW, 20);
		username.setMaxStringLength(16);
		username.setText(keep);
		y += 11 + 20 + 6;
		buttons.add(new Btn(rightX, y, rightW, 22, "Add offline account", false, this::addOffline));
		y += 22 + 18;

		buttons.add(new Btn(rightX, y, rightW, 22, "Use selected", false, this::useSelected));
		y += 22 + 4;
		buttons.add(new Btn(rightX, y, rightW, 22, "Delete selected", false, this::deleteSelected));

		buttons.add(new Btn(cx + cw - 80, this.height - 34, 80, 22, "Back", false,
				() -> mc.displayGuiScreen(new GuiMainMenu())));
	}

	@Override
	public void onGuiClosed() {
		Keyboard.enableRepeatEvents(false);
	}

	@Override
	public void updateScreen() {
		username.updateCursorCounter();
		// refresca por si .link guardó una cuenta nueva
		saved = AccountManager.INSTANCE.getAccounts();
		if (selected >= saved.size()) {
			selected = -1;
		}
		super.updateScreen();
	}

	// ------------------------------------------------------------------ dibujo

	@Override
	public void drawScreen(int mouseX, int mouseY, float partialTicks) {
		drawRect(0, 0, this.width, this.height, Theme.BG);

		// cabecera
		drawRect(0, 0, this.width, 34, Theme.SIDEBAR);
		drawRect(0, 34, this.width, 35, Theme.LINE);
		mc.fontRendererObj.drawStringWithShadow("Account Manager", cx, 13, Theme.TEXT);
		String cur = mc.getSession().getUsername();
		String curLabel = "Logged in as " + cur;
		mc.fontRendererObj.drawStringWithShadow(curLabel,
				cx + cw - mc.fontRendererObj.getStringWidth(curLabel), 13, Theme.TEXT_DIM);

		drawList(mouseX, mouseY, cur);
		drawRightPanel(mouseX, mouseY);

		// estado
		if (status != null && !status.isEmpty()) {
			mc.fontRendererObj.drawStringWithShadow(mc.fontRendererObj.trimStringToWidth(status, cw - 100), cx,
					this.height - 28, statusColor);
		}

		for (Btn b : buttons) {
			b.draw(mouseX, mouseY);
		}
		super.drawScreen(mouseX, mouseY, partialTicks);
	}

	private int visibleRows() {
		return Math.max(1, (bottom - top) / ROW_H);
	}

	private void drawList(int mouseX, int mouseY, String current) {
		drawRect(cx, top, cx + listW, bottom, Theme.SIDEBAR);
		outline(cx, top, cx + listW, bottom);

		mc.fontRendererObj.drawStringWithShadow("SAVED ACCOUNTS  " + saved.size(), cx, top - 12, Theme.TEXT_MUTED);

		int max = Math.max(0, saved.size() - visibleRows());
		scroll = Math.max(0, Math.min(scroll, max));

		if (saved.isEmpty()) {
			String a = "No saved accounts yet";
			String b = "Use \"Add Microsoft account\" or .link in-game";
			mc.fontRendererObj.drawStringWithShadow(a,
					cx + listW / 2 - mc.fontRendererObj.getStringWidth(a) / 2, top + (bottom - top) / 2 - 10,
					Theme.TEXT_DIM);
			mc.fontRendererObj.drawStringWithShadow(b,
					cx + listW / 2 - mc.fontRendererObj.getStringWidth(b) / 2, top + (bottom - top) / 2 + 2,
					Theme.TEXT_MUTED);
			return;
		}

		int y = top + 1;
		for (int i = scroll; i < saved.size() && y + ROW_H <= bottom; i++) {
			AccountManager.Saved s = saved.get(i);
			boolean hover = mouseX >= cx && mouseX < cx + listW - 6 && mouseY >= y && mouseY < y + ROW_H;
			boolean active = s.name.equalsIgnoreCase(current);
			int bg = i == selected ? Theme.ROW_ON : hover ? Theme.ROW_HOVER : Theme.ROW;
			drawRect(cx + 1, y, cx + listW - 1, y + ROW_H - 1, bg);
			if (i == selected) {
				drawRect(cx + 1, y, cx + 3, y + ROW_H - 1, Theme.accent());
			}
			mc.fontRendererObj.drawStringWithShadow(mc.fontRendererObj.trimStringToWidth(s.name, listW - 110),
					cx + 10, y + 5, Theme.TEXT);
			mc.fontRendererObj.drawStringWithShadow(s.isMicrosoft() ? "Microsoft" : "Offline", cx + 10, y + 15,
					s.isMicrosoft() ? 0xFF58A6FF : Theme.TEXT_MUTED);
			if (active) {
				String tag = "ACTIVE";
				mc.fontRendererObj.drawStringWithShadow(tag,
						cx + listW - 12 - mc.fontRendererObj.getStringWidth(tag), y + 10, OK);
			}
			y += ROW_H;
		}

		// barra de scroll
		if (max > 0) {
			int trackH = bottom - top - 2;
			int thumbH = Math.max(16, trackH * visibleRows() / saved.size());
			int thumbY = top + 1 + (trackH - thumbH) * scroll / max;
			drawRect(cx + listW - 4, top + 1, cx + listW - 1, bottom - 1, Theme.TRACK);
			drawRect(cx + listW - 4, thumbY, cx + listW - 1, thumbY + thumbH, Theme.OFF_KNOB);
		}
	}

	private void drawRightPanel(int mouseX, int mouseY) {
		int y = top + 24 + 18;
		mc.fontRendererObj.drawStringWithShadow("OFFLINE USERNAME", rightX, y - 1, Theme.TEXT_MUTED);

		// campo con borde propio y placeholder
		drawRect(rightX - 1, username.yPosition - 1, rightX + rightW + 1, username.yPosition + 21, Theme.LINE);
		drawRect(rightX, username.yPosition, rightX + rightW, username.yPosition + 20, Theme.FIELD);
		username.drawTextBox();
		if (username.getText().isEmpty() && !username.isFocused()) {
			mc.fontRendererObj.drawStringWithShadow("Username", rightX + 4, username.yPosition + 6,
					Theme.TEXT_MUTED);
		}

		int sepY = username.yPosition + 20 + 6 + 22 + 8;
		drawRect(rightX, sepY, rightX + rightW, sepY + 1, Theme.LINE);
	}

	private void outline(int x1, int y1, int x2, int y2) {
		drawRect(x1, y1, x2, y1 + 1, Theme.LINE);
		drawRect(x1, y2 - 1, x2, y2, Theme.LINE);
		drawRect(x1, y1, x1 + 1, y2, Theme.LINE);
		drawRect(x2 - 1, y1, x2, y2, Theme.LINE);
	}

	// ------------------------------------------------------------------ input

	@Override
	protected void keyTyped(char typedChar, int keyCode) throws IOException {
		if (keyCode == Keyboard.KEY_ESCAPE) {
			mc.displayGuiScreen(new GuiMainMenu());
			return;
		}
		if (username.isFocused()) {
			if (keyCode == Keyboard.KEY_RETURN) {
				addOffline();
				return;
			}
			username.textboxKeyTyped(typedChar, keyCode);
			return;
		}
		if (keyCode == Keyboard.KEY_RETURN) {
			useSelected();
		} else if (keyCode == Keyboard.KEY_DELETE) {
			deleteSelected();
		} else if (keyCode == Keyboard.KEY_UP && selected > 0) {
			selected--;
			ensureVisible();
		} else if (keyCode == Keyboard.KEY_DOWN && selected < saved.size() - 1) {
			selected++;
			ensureVisible();
		}
	}

	private void ensureVisible() {
		if (selected < scroll) {
			scroll = selected;
		} else if (selected >= scroll + visibleRows()) {
			scroll = selected - visibleRows() + 1;
		}
	}

	@Override
	protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
		super.mouseClicked(mouseX, mouseY, mouseButton);
		username.mouseClicked(mouseX, mouseY, mouseButton);
		if (mouseButton != 0) {
			return;
		}

		for (Btn b : buttons) {
			if (b.hit(mouseX, mouseY)) {
				mc.getSoundHandler()
						.playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.0F));
				b.action.run();
				return;
			}
		}

		if (mouseX >= cx && mouseX < cx + listW && mouseY >= top + 1 && mouseY < bottom) {
			int idx = scroll + (mouseY - top - 1) / ROW_H;
			if (idx < saved.size()) {
				long now = System.currentTimeMillis();
				boolean dbl = idx == selected && now - lastClick < 400;
				selected = idx;
				lastClick = now;
				if (dbl) {
					useSelected();
				}
			}
		}
	}

	@Override
	public void handleMouseInput() throws IOException {
		super.handleMouseInput();
		int wheel = Mouse.getEventDWheel();
		if (wheel != 0) {
			scroll += wheel > 0 ? -1 : 1;
		}
	}

	// ------------------------------------------------------------------ acciones

	private void setStatus(String text, int color) {
		this.status = text;
		this.statusColor = color;
	}

	/** Abre de una el login de Microsoft; al terminar guarda la cuenta e inicia sesión con ella. */
	private void addMicrosoft() {
		if (!busy.compareAndSet(false, true)) {
			return;
		}
		setStatus("Opening Microsoft login in your browser...", INFO);
		new Thread(() -> {
			try {
				MicrosoftAccount account = new MicrosoftAccount("", "", "", "");
				MicrosoftLogin.getRefreshToken(refreshToken -> {
					try {
						if (refreshToken == null || refreshToken.isEmpty()) {
							setStatus("Microsoft login failed", ERR);
							return;
						}
						setStatus("Signing in...", INFO);
						account.setRefreshToken(refreshToken);
						if (account.login()) {
							AccountManager.INSTANCE.addMicrosoft(account);
							saved = AccountManager.INSTANCE.getAccounts();
							setStatus("Added and logged in as " + account.getName(), OK);
						} else {
							String why = MicrosoftLogin.lastError;
							setStatus(why == null || why.isEmpty() ? "Login failed" : why, ERR);
						}
					} finally {
						busy.set(false);
					}
				});
			} catch (Exception e) {
				e.printStackTrace();
				setStatus("Could not start Microsoft login", ERR);
				busy.set(false);
			}
		}, "Tempu-AltLogin").start();
	}

	private void addOffline() {
		String name = username.getText().trim();
		if (name.isEmpty()) {
			setStatus("Type a username first", ERR);
			return;
		}
		AccountManager.INSTANCE.addCracked(name);
		AccountManager.Saved s = AccountManager.INSTANCE.find(name);
		AccountManager.INSTANCE.login(s);
		saved = AccountManager.INSTANCE.getAccounts();
		username.setText("");
		setStatus("Added and logged in as " + name + " (offline)", OK);
	}

	private void useSelected() {
		if (selected < 0 || selected >= saved.size()) {
			setStatus("Select an account first", ERR);
			return;
		}
		if (!busy.compareAndSet(false, true)) {
			return;
		}
		final AccountManager.Saved acc = saved.get(selected);
		setStatus("Logging in as " + acc.name + "...", INFO);
		new Thread(() -> {
			try {
				if (AccountManager.INSTANCE.login(acc)) {
					setStatus("Logged in as " + acc.name, OK);
				} else {
					String why = AccountManager.INSTANCE.lastError;
					setStatus(why == null || why.isEmpty() ? "Login failed" : why, ERR);
				}
				saved = AccountManager.INSTANCE.getAccounts();
			} finally {
				busy.set(false);
			}
		}, "Tempu-AltLogin").start();
	}

	private void deleteSelected() {
		if (selected < 0 || selected >= saved.size()) {
			setStatus("Select an account first", ERR);
			return;
		}
		String name = saved.get(selected).name;
		AccountManager.INSTANCE.remove(name);
		saved = AccountManager.INSTANCE.getAccounts();
		selected = -1;
		setStatus("Removed " + name, INFO);
	}

	// ------------------------------------------------------------------ botón

	private final class Btn {
		final int x, y, w, h;
		final String label;
		final boolean primary;
		final Runnable action;

		Btn(int x, int y, int w, int h, String label, boolean primary, Runnable action) {
			this.x = x;
			this.y = y;
			this.w = w;
			this.h = h;
			this.label = label;
			this.primary = primary;
			this.action = action;
		}

		boolean hit(int mx, int my) {
			return mx >= x && mx < x + w && my >= y && my < y + h;
		}

		void draw(int mx, int my) {
			boolean hover = hit(mx, my);
			int bg;
			if (primary) {
				bg = hover ? Theme.accent(255) : Theme.accent(220);
			} else {
				bg = hover ? Theme.ROW_HOVER : Theme.ROW;
			}
			drawRect(x - 1, y - 1, x + w + 1, y + h + 1, primary ? Theme.accent(255) : Theme.LINE);
			drawRect(x, y, x + w, y + h, bg);
			mc.fontRendererObj.drawStringWithShadow(label,
					x + w / 2 - mc.fontRendererObj.getStringWidth(label) / 2, y + (h - 8) / 2, Theme.TEXT);
		}
	}
}
