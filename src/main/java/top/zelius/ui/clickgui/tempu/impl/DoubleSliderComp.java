package top.zelius.ui.clickgui.tempu.impl;

import top.zelius.module.setting.impl.DoubleSliderValue;
import top.zelius.ui.clickgui.tempu.impl.api.Component;
import top.zelius.ui.clickgui.tempu.impl.api.GuiRender;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;

public class DoubleSliderComp extends Component {
	private static final int HEIGHT = 28;

	private final DoubleSliderValue slider;
	private final ModuleComp module;
	private boolean mouseDown;
	private Helping mode = Helping.NONE;

	public DoubleSliderComp(DoubleSliderValue doubleSlider, ModuleComp module) {
		this.slider = doubleSlider;
		this.module = module;
	}

	@Override
	public int getHeight() {
		return HEIGHT;
	}

	private float frac(double value) {
		double min = slider.getMin();
		double max = slider.getMax();
		if (max - min == 0.0D) {
			return 0F;
		}
		return GuiRender.clamp((float) ((value - min) / (max - min)), 0F, 1F);
	}

	@Override
	public void updateComponent(int mx, int my) {
		super.updateComponent(mx, my);
		if (!mouseDown || w <= 0) {
			mode = Helping.NONE;
			return;
		}
		double min = slider.getMin();
		double max = slider.getMax();
		double pressed = Math.min(w, Math.max(0, mx - x));
		double value = GuiRender.round(pressed / (double) w * (max - min) + min, 2);
		double curMin = slider.getInputMin();
		double curMax = slider.getInputMax();

		if (mode == Helping.NONE) {
			double minX = x + w * frac(curMin);
			double maxX = x + w * frac(curMax);
			double dMin = Math.abs(mx - minX);
			double dMax = Math.abs(mx - maxX);
			if (dMin == dMax) {
				mode = mx < minX ? Helping.MIN : Helping.MAX;
			} else {
				mode = dMin < dMax ? Helping.MIN : Helping.MAX;
			}
		}

		if (mode == Helping.MIN) {
			if (pressed == 0.0D) {
				slider.setValueMin(slider.getMin());
			} else {
				slider.setValueMin(Math.min(value, curMax));
			}
		} else if (mode == Helping.MAX) {
			slider.setValueMax(Math.max(value, curMin));
		}
	}

	@Override
	public void renderComponent() {
		float a = frac(slider.getInputMin());
		float b = frac(slider.getInputMax());
		float ty = y + 18;
		float x1 = x + w * a;
		float x2 = x + w * b;

		GuiRender.text(GuiRender.trim(slider.getName(), w - 70), x, y + 4, Theme.TEXT_DIM);
		GuiRender.textRight(GuiRender.fmt(slider.getInputMin()) + " - " + GuiRender.fmt(slider.getInputMax()),
				x + w, y + 4, Theme.accent());

		GuiRender.roundedRect(x, ty, w, 4, 2, Theme.TRACK);
		GuiRender.roundedRect(x1, ty, Math.max(4F, x2 - x1), 4, 2, Theme.accent());
		if (mouseDown) {
			GuiRender.circle(mode == Helping.MIN ? x1 : x2, ty + 2, 8F, Theme.accent(0x30));
		}
		GuiRender.circle(x1, ty + 2, 4.5F, 0xFFFFFFFF);
		GuiRender.circle(x2, ty + 2, 4.5F, 0xFFFFFFFF);
	}

	@Override
	public void mouseClicked(int mx, int my, int b) {
		if (b == 0 && module.open && GuiRender.inside(mx, my, x - 4, y + 2, w + 8, HEIGHT - 2)) {
			mouseDown = true;
			mode = Helping.NONE;
		}
	}

	@Override
	public void mouseReleased(int mx, int my, int m) {
		mouseDown = false;
		mode = Helping.NONE;
	}

	public enum Helping {
		MIN, MAX, NONE
	}
}
