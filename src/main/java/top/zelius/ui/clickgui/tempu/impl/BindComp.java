package top.zelius.ui.clickgui.tempu.impl;

import org.lwjgl.input.Keyboard;

import top.zelius.module.impl.visuals.ClickGui;
import top.zelius.ui.clickgui.tempu.impl.api.Component;
import top.zelius.ui.clickgui.tempu.impl.api.GuiRender;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;

public class BindComp extends Component {
  private static final int HEIGHT = 20;

  private boolean isBinding;
  private final ModuleComp p;

  public BindComp(ModuleComp b) {
    this.p = b;
  }

  public boolean isBinding() {
    return isBinding;
  }

  public void cancel() {
    isBinding = false;
  }

  @Override
  public int getHeight() {
    return HEIGHT;
  }

  @Override
  public void renderComponent() {
    String label = isBinding ? "Press a key..." : String.valueOf(Keyboard.getKeyName(p.mod.getKey()));
    int pillW = GuiRender.textWidth(label) + 14;
    int pillH = 14;
    int px = x + w - pillW;
    int py = y + 3;
    boolean hov = hoverAllowed && GuiRender.inside(mouseX, mouseY, x, y, w, HEIGHT);

    GuiRender.text("Keybind", x, y + 6, Theme.TEXT_DIM);
    if (isBinding) {
      float pulse = (float) (Math.sin(System.currentTimeMillis() / 180.0D) * 0.5D + 0.5D);
      GuiRender.roundedRect(px, py, pillW, pillH, 4, Theme.accent(0x26));
      GuiRender.roundedOutline(px, py, pillW, pillH, 4, 1F, Theme.accent(0x70 + (int) (0x80 * pulse)));
      GuiRender.textCentered(label, px + pillW / 2F, py + 3, Theme.accent());
    } else {
      GuiRender.roundedRect(px, py, pillW, pillH, 4, hov ? 0xFF1B2133 : 0xFF141926);
      GuiRender.textCentered(label, px + pillW / 2F, py + 3, Theme.TEXT);
    }
  }

  @Override
  public void mouseClicked(int mx, int my, int b) {
    if (b == 0 && p.open && GuiRender.inside(mx, my, x, y, w, HEIGHT)) {
      isBinding = !isBinding;
    }
  }

  @Override
  public void keyTyped(char t, int k) {
    if (isBinding) {
      if (k == Keyboard.KEY_ESCAPE) {
        // ESC quita el bind (queda en NONE); el ClickGui no puede quedarse sin tecla
        if (!(this.p.mod instanceof ClickGui)) {
          this.p.mod.setKey(Keyboard.KEY_NONE);
        }
        isBinding = false;
        return;
      }
      this.p.mod.setKey((k == 11 && this.p.mod instanceof ClickGui) ? 28 : k);
      isBinding = false;
    }
  }
}
