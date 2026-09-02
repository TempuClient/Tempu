package top.zelius.module.impl.visuals;

import org.lwjgl.input.Keyboard;

import top.zelius.Tempu;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.player.TickEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.ModeValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.ui.clickgui.raven.ClickGUI;
import top.zelius.utils.player.PlayerUtil;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;

@ModuleInfo(name = "ClickGui", category = Category.Visuals, key = Keyboard.KEY_RSHIFT)
public class ClickGui extends Module {

  // public ModeValue waifuMode = new ModeValue("Waifu", "Megumin", "Megumin",
  // "Kurumi");
  public ModeValue clientTheme = new ModeValue("Color", "Static", "Rainbow", "Pastel", "Memories", "Lilith", "Static",
      "Cantina");
  public ModeValue backGroundMode = new ModeValue("BackGround", "None", "Gradient", "Normal", "None");
  public SliderValue clickGuiColor = new SliderValue("ClickGui Color [H/S/B]", 0, 0, 350, 10);
  public SliderValue saturation = new SliderValue("Saturation [H/S/B]", 1.0, 0.0, 1.0, 0.1);
  private final KeyBinding[] moveKeys = new KeyBinding[] { mc.gameSettings.keyBindForward, mc.gameSettings.keyBindBack,
      mc.gameSettings.keyBindRight, mc.gameSettings.keyBindLeft, mc.gameSettings.keyBindJump,
      mc.gameSettings.keyBindSprint, mc.gameSettings.keyBindSneak };

  public ClickGui() {
    this.registerSetting(clientTheme, backGroundMode, clickGuiColor, saturation);
  }

  @Override
  public void onEnable() {
    if (PlayerUtil.inGame() && mc.currentScreen != Tempu.instance.getTempuGui()) {
      mc.displayGuiScreen(Tempu.instance.getTempuGui());
    }
  }

  @Override
  public void onDisable() {
    if (PlayerUtil.inGame() && mc.currentScreen instanceof ClickGUI) {
      mc.displayGuiScreen(null);
    }
  }

  @EventLink
  public void onTick(TickEvent e) {
    for (KeyBinding bind : moveKeys) {
      bind.pressed = GameSettings.isKeyDown(bind);
    }
  }
}
