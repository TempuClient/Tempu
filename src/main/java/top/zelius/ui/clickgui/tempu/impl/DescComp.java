package top.zelius.ui.clickgui.tempu.impl;

import java.util.ArrayList;
import java.util.List;

import top.zelius.module.setting.impl.DescValue;
import top.zelius.ui.clickgui.tempu.impl.api.Component;
import top.zelius.ui.clickgui.tempu.impl.api.GuiRender;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;

public class DescComp extends Component {
	private final DescValue desc;
	private List<String> lines = new ArrayList<>();
	private String cachedText = null;
	private int cachedW = -1;

	public DescComp(DescValue desc, ModuleComp b) {
		this.desc = desc;
		this.lines.add("");
	}

	@Override
	public void layout(int x, int y, int w) {
		super.layout(x, y, w);
		String text = desc.getDesc();
		if (w != cachedW || text == null || !text.equals(cachedText)) {
			cachedW = w;
			cachedText = text;
			lines = GuiRender.wrap(text, w);
		}
	}

	@Override
	public int getHeight() {
		return lines.size() * 10 + 6;
	}

	@Override
	public void renderComponent() {
		int ly = y + 3;
		for (String line : lines) {
			GuiRender.text(line, x, ly, Theme.TEXT_MUTED);
			ly += 10;
		}
	}
}
