package top.zelius;

import java.util.ConcurrentModificationException;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import top.zelius.command.CommandManager;
import top.zelius.config.ConfigManager;
import top.zelius.config.HudConfig;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.api.EventBus;
import top.zelius.event.impl.other.ClickGuiEvent;
import top.zelius.event.impl.other.GameEvent;
import top.zelius.event.impl.player.TickEvent;
import top.zelius.module.ModuleManager;
import top.zelius.ui.clickgui.tempu.ClickGUI;
import top.zelius.utils.Loona;
import top.zelius.utils.font.FontUtil;
import top.zelius.utils.reflect.ReflectUtil;
import lombok.Getter;
import net.minecraft.client.Minecraft;

@Getter
public enum Tempu {
  instance;

  private CommandManager commandManager;
  private ConfigManager configManager;
  private HudConfig hudConfig;
  private ModuleManager moduleManager;
  private ClickGUI tempuGui;
  private EventBus eventBus = new EventBus();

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
    getOptimization(Minecraft.getMinecraft());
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
    try {
      Minecraft mc = Loona.mc;
      configManager.applyPendingEnabled();
      moduleManager.getModule().forEach(module -> {
        if (mc.currentScreen == null) {
          module.keybind();
        } else if (mc.currentScreen instanceof ClickGUI) {
          eventBus.post(new ClickGuiEvent());
        }
      });
    } catch (ConcurrentModificationException e) {
    }
  }

  private void getOptimization(Minecraft mc) {
    if (ReflectUtil.isOptifineLoaded()) {
      try {
        Map<String, Boolean> settings = Stream.of(new Object[][] { { "ofFastRender", !ReflectUtil.isShaders() },
            { "ofChunkUpdatesDynamic", true }, { "ofSmartAnimations", true }, { "ofShowGlErrors", false },
            { "ofRenderRegions", true }, { "ofSmoothFps", false }, { "ofFastMath", true } })
            .collect(Collectors.toMap(data -> (String) data[0], data -> (Boolean) data[1]));

        settings.forEach((key, value) -> ReflectUtil.setGameSetting(mc, key, value));
      } catch (Exception e) {
      }
    }
    mc.gameSettings.useVbo = true;
  }
}
