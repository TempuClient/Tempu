package top.zelius.module.impl.visuals;

import static top.zelius.ui.clickgui.EditHudPositionScreen.arrayListX;
import static top.zelius.ui.clickgui.EditHudPositionScreen.arrayListY;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import top.zelius.Tempu;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.render.RenderEvent;
import top.zelius.module.ModuleManager;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.impl.visuals.hud.HudColorScheme;
import top.zelius.module.impl.visuals.hud.HudFont;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.ModeValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.ui.clickgui.EditHudPositionScreen;
import top.zelius.ui.clickgui.tempu.ClickGUI;
import top.zelius.utils.misc.HiddenUtil;
import top.zelius.utils.pos.Position;
import top.zelius.utils.pos.PositionUtil;
import net.minecraft.client.gui.Gui;

@ModuleInfo(name = "HUD", category = Category.Visuals)
public class HUD extends Module {

  private static final int MARGIN = 2;
  private static final int BACKGROUND_COLOR = new Color(0, 0, 0, 100).getRGB();

  private final ModeValue colorMode = new ModeValue("Theme", HudColorScheme.STATIC.displayName(),
      HudColorScheme.displayNames());
  private final ModeValue fontMode = new ModeValue("Font", HudFont.MINECRAFT.displayName(), HudFont.displayNames());
  private final SliderValue arrayColor = new SliderValue("Array Color [H/S/B]", 0, 0, 350, 10);
  private final SliderValue saturation = new SliderValue("Saturation [H/S/B]", 1.0, 0.0, 1.0, 0.1);
  private final BooleanValue editPosition = new BooleanValue("Edit Position", false);
  private final BooleanValue noRenderModules = new BooleanValue("No Render Modules", true);
  private final BooleanValue background = new BooleanValue("Background", true);
  private final BooleanValue lowercase = new BooleanValue("Lowercase", false);
  public final BooleanValue suffix = new BooleanValue("Suffix", false);

  public HUD() {
    registerSetting(fontMode, colorMode, arrayColor, saturation, editPosition, noRenderModules, background,
        lowercase, suffix);
  }

  @Override
  public void onEnable() {
    Tempu.instance.getModuleManager().sort();
  }

  @Override
  public void guiButtonToggled(BooleanValue b) {
    if (b == editPosition) {
      editPosition.disable();
      mc.displayGuiScreen(new EditHudPositionScreen());
    }
  }

  @EventLink
  public void onDraw(RenderEvent e) {
    if (!e.is2D() || mc.gameSettings.showDebugInfo || mc.currentScreen instanceof ClickGUI) {
      return;
    }

    HiddenUtil.setVisible(!noRenderModules.isToggled());

    ModuleManager moduleManager = Tempu.instance.getModuleManager();
    if (isBottomAligned()) {
      moduleManager.sort();
    }

    List<Module> modules = new ArrayList<>(moduleManager.getModule());
    if (modules.isEmpty()) {
      return;
    }

    int boxWidth = moduleManager.getLongestActiveModule(mc.fontRendererObj);
    int boxHeight = moduleManager.getBoxHeight(mc.fontRendererObj, MARGIN);
    keepListOnScreen(boxWidth, boxHeight);

    HudFont font = HudFont.fromName(fontMode.getMode());
    HudColorScheme scheme = HudColorScheme.fromName(colorMode.getMode());
    float hue = (arrayColor.getInputToFloat() % 360) / 360.0f;
    int y = arrayListY.get();

    for (Module module : modules) {
      if (module.isEnabled() && module.isListed()) {
        int color = scheme.color(y, hue, saturation.getInputToFloat());
        y += mc.fontRendererObj.FONT_HEIGHT + MARGIN;
        drawEntry(font, entryText(module), boxWidth, y, color);
      }
    }
  }

  private String entryText(Module module) {
    String text = module.getModuleInfo().name();
    if (suffix.isToggled()) {
      text += " §7" + module.getSuffix();
    }
    return lowercase.isToggled() ? text.toLowerCase() : text;
  }

  private void drawEntry(HudFont font, String text, int boxWidth, int y, int color) {
    int textWidth = font.width(text);
    boolean rightAligned = isRightAligned();
    int x = arrayListX.get();

    if (background.isToggled()) {
      int backgroundWidth = textWidth + (rightAligned ? 5 : 4);
      int left = rightAligned ? x + boxWidth + 4 : x - 3;
      int right = rightAligned ? x + (boxWidth - backgroundWidth) : x + backgroundWidth;
      Gui.drawRect(left, y, right, y + mc.fontRendererObj.FONT_HEIGHT + 2, BACKGROUND_COLOR);
    }

    float textX = rightAligned ? x + (boxWidth - textWidth) : x;
    font.draw(text, textX, y + 2, color);
  }

  private void keepListOnScreen(int boxWidth, int boxHeight) {
    if (arrayListX.get() < 0) {
      arrayListX.set(MARGIN);
    }
    if (arrayListY.get() < 0) {
      arrayListY.set(MARGIN);
    }
    if (arrayListX.get() + boxWidth > mc.displayWidth / 2) {
      arrayListX.set(mc.displayWidth / 2 - boxWidth - MARGIN);
    }
    if (arrayListY.get() + boxHeight > mc.displayHeight / 2) {
      arrayListY.set(mc.displayHeight / 2 - boxHeight);
    }
  }

  private boolean isRightAligned() {
    Position position = PositionUtil.getPositionMode();
    return position == Position.UPRIGHT || position == Position.DOWNRIGHT;
  }

  private boolean isBottomAligned() {
    Position position = PositionUtil.getPositionMode();
    return position == Position.DOWNLEFT || position == Position.DOWNRIGHT;
  }
}
