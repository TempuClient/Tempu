package top.zelius.module.impl.visuals;

import java.awt.Color;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.render.RenderEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.utils.helpers.CPSHelper;
import top.zelius.utils.helpers.CPSHelper.MouseButton;
import net.minecraft.client.gui.ScaledResolution;

@ModuleInfo(name = "CpsDisplay", category = Category.Visuals)
public class CpsDisplay extends Module {

	private static final int LEFT_OFFSET = -5;
	private static final int RIGHT_OFFSET = 72;

	private final BooleanValue showLeft = new BooleanValue("Left button", true);
	private final BooleanValue showRight = new BooleanValue("Right button", false);
	private final SliderValue color = new SliderValue("Color [H/S/B]", 0, 0, 350, 10);

	public CpsDisplay() {
		registerSetting(showLeft, showRight, color);
	}

	@EventLink
	public void onDraw(RenderEvent e) {
		if (!e.is2D() || mc.currentScreen != null || mc.gameSettings.showDebugInfo) {
			return;
		}

		ScaledResolution resolution = new ScaledResolution(mc);
		int centerX = resolution.getScaledWidth() / 2;
		int y = resolution.getScaledHeight() / 100;

		if (showLeft.isToggled()) {
			draw(CPSHelper.getCPS(MouseButton.LEFT) + " Left CPS", centerX + LEFT_OFFSET, y);
		}
		if (showRight.isToggled()) {
			draw("Right CPS " + CPSHelper.getCPS(MouseButton.RIGHT), centerX + RIGHT_OFFSET, y);
		}
	}

	private void draw(String text, int rightEdgeX, int y) {
		int x = rightEdgeX - mc.fontRendererObj.getStringWidth(text);
		int rgb = Color.getHSBColor((color.getInputToFloat() % 360) / 360.0f, 1.0f, 1.0f).getRGB();
		mc.fontRendererObj.drawString(text, x, y, rgb, true);
	}
}
