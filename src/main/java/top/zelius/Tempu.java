package top.zelius;

import java.util.ArrayList;

import top.zelius.command.CommandManager;
import top.zelius.config.ConfigManager;
import top.zelius.config.HudConfig;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.api.EventBus;
import top.zelius.event.impl.other.ClickGuiEvent;
import top.zelius.event.impl.other.GameEvent;
import top.zelius.event.impl.player.TickEvent;
import top.zelius.module.ModuleManager;
import top.zelius.module.impl.Module;
import top.zelius.ui.clickgui.tempu.ClickGUI;
import top.zelius.utils.font.FontUtil;
import top.zelius.utils.reflect.ReflectUtil;
import lombok.Getter;
import net.minecraft.client.Minecraft;

@Getter
public enum Tempu {
  instance;

  private final EventBus eventBus = new EventBus();
  private CommandManager commandManager;
  private ConfigManager configManager;
  private HudConfig hudConfig;
  private ModuleManager moduleManager;
  private ClickGUI tempuGui;

  public void startClient() {
    eventBus.register(this);
    FontUtil.bootstrap();

    eventBus.post(new GameEvent.StartEvent());
    commandManager = new CommandManager();
    moduleManager = new ModuleManager();
    tempuGui = new ClickGUI();
    configManager = new ConfigManager();
    hudConfig = new HudConfig();
    hudConfig.applyHud();
    configManager.loadOnStartup();
    Runtime.getRuntime().addShutdownHook(new Thread(this::saveAll, "Tempu-Save"));
    applyOptifineSettings(Minecraft.getMinecraft());
  }

  /** Guarda ajustes de modulos, binds, config activa y posiciones del HUD / ClickGUI. */
  public void saveAll() {
    try {
      if (configManager != null && moduleManager != null) {
        configManager.save();
      }
      if (hudConfig != null && tempuGui != null) {
        hudConfig.saveHud();
      }
    } catch (RuntimeException e) {
      e.printStackTrace();
    }
  }

  @EventLink
  public void onTickPost(TickEvent.Post event) {
    Minecraft mc = Minecraft.getMinecraft();
    configManager.applyPendingEnabled();

    if (mc.currentScreen == null) {
      // Iterate over a copy: toggling a module may change the module list.
      for (Module module : new ArrayList<>(moduleManager.getModule())) {
        module.keybind();
      }
    } else if (mc.currentScreen instanceof ClickGUI) {
      eventBus.post(new ClickGuiEvent());
    }
  }

  private void applyOptifineSettings(Minecraft mc) {
    if (ReflectUtil.isOptifineLoaded()) {
      boolean fastRender = !ReflectUtil.isShaders();
      ReflectUtil.setGameSetting(mc, "ofFastRender", fastRender);
      ReflectUtil.setGameSetting(mc, "ofChunkUpdatesDynamic", true);
      ReflectUtil.setGameSetting(mc, "ofSmartAnimations", true);
      ReflectUtil.setGameSetting(mc, "ofShowGlErrors", false);
      ReflectUtil.setGameSetting(mc, "ofRenderRegions", true);
      ReflectUtil.setGameSetting(mc, "ofSmoothFps", false);
      ReflectUtil.setGameSetting(mc, "ofFastMath", true);
    }
    mc.gameSettings.useVbo = true;
  }
}
