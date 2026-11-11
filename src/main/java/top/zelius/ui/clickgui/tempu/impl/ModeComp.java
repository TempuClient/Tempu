package top.zelius.ui.clickgui.tempu.impl;

import top.zelius.module.setting.impl.ModeValue;
import top.zelius.ui.clickgui.tempu.impl.api.Component;
import top.zelius.ui.clickgui.tempu.impl.api.GuiRender;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;

public class ModeComp extends Component {
	private static final int HEIGHT = 20;

	private final ModeValue mode;
	private final ModuleComp module;

	public ModeComp(ModeValue desc, ModuleComp b) {
		this.mode = desc;
		this.module = b;
	}

	@Override
	public int getHeight() {
		return HEIGHT;
	}

	@Override
	public void renderComponent() {
		String value = String.valueOf(mode.getMode());
		int pillW = GuiRender.textWidth(value) + 24;
		int pillH = 14;
		int px = x + w - pillW;
		int py = y + 3;
		boolean hov = hoverAllowed && GuiRender.inside(mouseX, mouseY, x, y, w, HEIGHT);

		GuiRender.text(GuiRender.trim(mode.getName(), w - pillW - 8), x, y + 6, Theme.TEXT_DIM);
		GuiRender.roundedRect(px, py, pillW, pillH, 4, Theme.accent(hov ? 0x3A : 0x24));
		GuiRender.chevron(px + 7, py + pillH / 2F, 2.5F, 180F, 1.1F, hov ? Theme.TEXT : Theme.TEXT_MUTED);
		GuiRender.chevron(px + pillW - 7, py + pillH / 2F, 2.5F, 0F, 1.1F, hov ? Theme.TEXT : Theme.TEXT_MUTED);
		GuiRender.textCentered(value, px + pillW / 2F, py + 3, Theme.accent());
	}

	@Override
	public void mouseClicked(int mx, int my, int b) {
		if (module.open && GuiRender.inside(mx, my, x, y, w, HEIGHT)) {
			if (b == 0) {
				mode.increment();
			} else if (b == 1) {
				mode.decrement();
			}
		}
	}
}
