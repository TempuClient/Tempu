package top.zelius.ui.clickgui.tempu.impl.api;

import net.minecraft.client.Minecraft;

public class Component {

    protected static final Minecraft mc = Minecraft.getMinecraft();

	/** Layout actual (lo asigna el padre antes de dibujar). */
	protected int x;
	protected int y;
	protected int w;
	protected int mouseX;
	protected int mouseY;
	protected boolean hoverAllowed = true;

	public void layout(int x, int y, int w) {
		this.x = x;
		this.y = y;
		this.w = w;
	}

	public void setHoverAllowed(boolean hoverAllowed) {
		this.hoverAllowed = hoverAllowed;
	}

	public void renderComponent() { }

	public void updateComponent(int mouseX, int mouseY) {
		this.mouseX = mouseX;
		this.mouseY = mouseY;
	}

	public void mouseClicked(int mouseX, int mouseY, int button) { }
	public void mouseReleased(int mouseX, int mouseY, int mouseButton) { }
	public void keyTyped(char typedChar, int key) { }

	public int getHeight() {
		return 0;
	}

	protected boolean isHovered() {
		return hoverAllowed && GuiRender.inside(mouseX, mouseY, x, y, w, getHeight());
	}
}
