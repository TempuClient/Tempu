package top.zelius.ui.clickgui.tempu.impl;

import top.zelius.module.setting.impl.SliderValue;
import top.zelius.ui.clickgui.tempu.impl.api.Component;
import top.zelius.ui.clickgui.tempu.impl.api.GuiRender;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;

public class SliderComp extends Component {
	private static final int HEIGHT = 28;

	private final SliderValue v;
	private final ModuleComp p;
	private boolean dragging = false;
	private float shown = -1F;
	private float knob = 4.5F;

	public SliderComp(SliderValue v, ModuleComp b) {
		this.v = v;
		this.p = b;
	}

	@Override
	public int getHeight() {
		return HEIGHT;
	}

	private float fraction() {
		double min = v.getMin();
		double max = v.getMax();
		double in = v.getInput();
		if (max - min == 0.0D) {
			return 0F;
		}
		return GuiRender.clamp((float) ((in - min) / (max - min)), 0F, 1F);
	}

	@Override
	public void updateComponent(int mx, int my) {
		super.updateComponent(mx, my);
		if (dragging && w > 0) {
			double min = v.getMin();
			double max = v.getMax();
			double d = Math.min(w, Math.max(0, mx - x));
			if (d == 0.0D) {
				v.setValue(v.getMin());
			} else {
				v.setValue(GuiRender.round(d / (double) w * (max - min) + min, 2));
			}
		}
		float target = fraction();
		shown = (shown < 0F || dragging) ? target : GuiRender.approach(shown, target, 22F);
		boolean hot = dragging || (hoverAllowed && GuiRender.inside(mx, my, x - 4, y + 2, w + 8, HEIGHT - 2));
		knob = GuiRender.approach(knob, hot ? 5.5F : 4.5F, 20F);
	}

	@Override
	public void renderComponent() {
		float frac = shown < 0F ? fraction() : shown;
		float ty = y + 18;
		float fill = w * frac;

		GuiRender.text(GuiRender.trim(v.getName(), w - 50), x, y + 4, Theme.TEXT_DIM);
		GuiRender.textRight(GuiRender.fmt(v.getInput()), x + w, y + 4, Theme.accent());

		GuiRender.roundedRect(x, ty, w, 4, 2, Theme.TRACK);
		if (fill > 0F) {
			GuiRender.roundedRect(x, ty, Math.max(4F, fill), 4, 2, Theme.accent());
		}
		if (dragging) {
			GuiRender.circle(x + fill, ty + 2, knob + 3.5F, Theme.accent(0x30));
		}
		GuiRender.circle(x + fill, ty + 2, knob, 0xFFFFFFFF);
	}

	@Override
	public void mouseClicked(int mx, int my, int b) {
		if (b == 0 && p.open && GuiRender.inside(mx, my, x - 4, y + 2, w + 8, HEIGHT - 2)) {
			dragging = true;
		}
	}

	@Override
	public void mouseReleased(int mx, int my, int m) {
		dragging = false;
	}
}
