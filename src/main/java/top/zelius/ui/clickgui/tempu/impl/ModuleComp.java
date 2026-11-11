package top.zelius.ui.clickgui.tempu.impl;

import java.util.ArrayList;

import top.zelius.module.impl.Module;
import top.zelius.module.setting.Setting;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.DescValue;
import top.zelius.module.setting.impl.DoubleSliderValue;
import top.zelius.module.setting.impl.ModeValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.ui.clickgui.tempu.impl.api.Component;
import top.zelius.ui.clickgui.tempu.impl.api.GuiRender;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;

public class ModuleComp extends Component {
	public static final int HEAD_H = 26;
	private static final int PAD_X = 10;
	private static final int PAD_TOP = 5;
	private static final int PAD_BOTTOM = 6;

	public Module mod;
	public CategoryComp category;
	private final ArrayList<Component> settings;
	private final BindComp bind;
	public boolean open;

	private final String name;
	private boolean showTag;
	private float expand;
	private float hover;
	private float enabledAnim;

	public ModuleComp(Module mod, CategoryComp p) {
		this.mod = mod;
		this.category = p;
		this.settings = new ArrayList<>();
		this.open = false;
		this.name = mod.getModuleInfo().name();
		this.enabledAnim = mod.isEnabled() ? 1F : 0F;

		this.mod.getSettings().forEach(setting -> addComp(setting));

		this.bind = new BindComp(this);
		this.settings.add(this.bind);
	}

	public String getName() {
		return name;
	}

	public void setShowTag(boolean showTag) {
		this.showTag = showTag;
	}

	public boolean isBinding() {
		return bind.isBinding();
	}

	public void cancelBind() {
		bind.cancel();
	}

	@Override
	public void layout(int x, int y, int w) {
		super.layout(x, y, w);
		int cy = y + HEAD_H + PAD_TOP;
		for (Component c : settings) {
			c.layout(x + PAD_X, cy, w - PAD_X * 2);
			cy += c.getHeight();
		}
	}

	private int settingsHeight() {
		int h = PAD_TOP + PAD_BOTTOM;
		for (Component c : settings) {
			h += c.getHeight();
		}
		return h;
	}

	/** Altura actual (animada) de la tarjeta. */
	@Override
	public int getHeight() {
		return HEAD_H + Math.round(settingsHeight() * expand);
	}

	@Override
	public void updateComponent(int mx, int my) {
		super.updateComponent(mx, my);
		boolean over = hoverAllowed && isMouseOnButton(mx, my);
		hover = GuiRender.approach(hover, over ? 1F : 0F, 16F);
		enabledAnim = GuiRender.approach(enabledAnim, mod.isEnabled() ? 1F : 0F, 14F);
		expand = GuiRender.approach(expand, open ? 1F : 0F, 14F);

		if (open || expand > 0F) {
			for (Component c : settings) {
				c.setHoverAllowed(hoverAllowed);
				c.updateComponent(mx, my);
			}
		}
	}

	@Override
	public void renderComponent() {
		int h = getHeight();
		boolean canToggle = mod.canBeEnabled();

		int bg = GuiRender.lerp(Theme.ROW, Theme.ROW_HOVER, hover);
		bg = GuiRender.lerp(bg, Theme.ROW_ON, enabledAnim);
		GuiRender.roundedRect(x, y, w, h, 6, bg);

		if (enabledAnim > 0.01F) {
			GuiRender.roundedRect(x, y + 6, 3, HEAD_H - 12, 1.5F, GuiRender.alpha(Theme.accent(), enabledAnim));
		}

		int nameColor = !canToggle ? Theme.TEXT_MUTED
				: GuiRender.lerp(0xFFA9B3C7, 0xFFFFFFFF, enabledAnim);
		GuiRender.text(name, x + 12, y + 9, nameColor);
		if (showTag && category != null && category.getCategory() != null) {
			GuiRender.text(String.valueOf(category.getCategory().getName()),
					x + 12 + GuiRender.textWidth(name) + 8, y + 9, Theme.TEXT_MUTED);
		}

		if (canToggle) {
			GuiRender.toggle(x + w - 12 - 24, y + 8, 24, 10, enabledAnim);
			GuiRender.chevron(x + w - 12 - 24 - 14, y + HEAD_H / 2F, 3F, 90F * expand, 1.2F,
					GuiRender.lerp(Theme.TEXT_MUTED, Theme.TEXT, Math.max(hover, expand)));
		}

		if (expand > 0.01F) {
			float old = GuiRender.alphaMul;
			GuiRender.alphaMul = old * expand;
			GuiRender.pushScissor(x, y + HEAD_H, w, h - HEAD_H);
			GuiRender.rect(x + PAD_X, y + HEAD_H, w - PAD_X * 2, 1, Theme.LINE);
			for (Component c : settings) {
				c.renderComponent();
			}
			GuiRender.popScissor();
			GuiRender.alphaMul = old;
		}
	}

	@Override
	public void mouseClicked(int mx, int my, int b) {
		if (mod.canBeEnabled() && isMouseOnButton(mx, my)) {
			if (b == 0) {
				int chevL = x + w - 12 - 24 - 24;
				int chevR = x + w - 12 - 24 - 2;
				if (mx >= chevL && mx < chevR) {
					toggleOpen();
				} else {
					mod.toggle();
				}
			} else if (b == 1) {
				toggleOpen();
			}
		}

		if (open && my >= y + HEAD_H && my < y + getHeight()) {
			for (Component c : settings) {
				c.mouseClicked(mx, my, b);
			}
		}
	}

	private void toggleOpen() {
		open = !open;
		if (!open) {
			bind.cancel();
		}
	}

	@Override
	public void mouseReleased(int mx, int my, int m) {
		settings.forEach(comp -> comp.mouseReleased(mx, my, m));
	}

	@Override
	public void keyTyped(char t, int k) {
		settings.forEach(comp -> comp.keyTyped(t, k));
	}

	public boolean isMouseOnButton(int mx, int my) {
		return mx >= x && mx < x + w && my >= y && my < y + HEAD_H;
	}

	private void addComp(Setting setting) {
		if (setting instanceof SliderValue) {
			settings.add(new SliderComp((SliderValue) setting, this));
		} else if (setting instanceof BooleanValue) {
			settings.add(new BooleanComp(mod, (BooleanValue) setting, this));
		} else if (setting instanceof DescValue) {
			settings.add(new DescComp((DescValue) setting, this));
		} else if (setting instanceof DoubleSliderValue) {
			settings.add(new DoubleSliderComp((DoubleSliderValue) setting, this));
		} else if (setting instanceof ModeValue) {
			settings.add(new ModeComp((ModeValue) setting, this));
		}
	}
}
