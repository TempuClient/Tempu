package top.zelius.ui.clickgui.tempu.impl;

import top.zelius.module.impl.Module;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.ui.clickgui.tempu.impl.api.Component;
import top.zelius.ui.clickgui.tempu.impl.api.GuiRender;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;

public class BooleanComp extends Component {
	private static final int HEIGHT = 20;

	private final Module mod;
	private final BooleanValue setting;
	private final ModuleComp module;
	private float anim;

	public BooleanComp(Module mod, BooleanValue op, ModuleComp b) {
		this.mod = mod;
		this.setting = op;
		this.module = b;
		this.anim = op.isToggled() ? 1F : 0F;
	}

	@Override
	public int getHeight() {
		return HEIGHT;
	}

	@Override
	public void updateComponent(int mx, int my) {
		super.updateComponent(mx, my);
		anim = GuiRender.approach(anim, setting.isToggled() ? 1F : 0F, 18F);
	}

	@Override
	public void renderComponent() {
		int col = GuiRender.lerp(Theme.TEXT_DIM, Theme.TEXT, anim);
		GuiRender.text(GuiRender.trim(setting.getName(), w - 30), x, y + 6, col);
		GuiRender.toggle(x + w - 20, y + 5, 20, 10, anim);
	}

	@Override
	public void mouseClicked(int mx, int my, int b) {
		if (b == 0 && module.open && GuiRender.inside(mx, my, x, y, w, HEIGHT)) {
			setting.toggle();
			mod.guiButtonToggled(setting);
		}
	}
}
