package top.zelius.config;

import static top.zelius.utils.MinecraftHolder.mc;
import static top.zelius.ui.clickgui.EditHudPositionScreen.ArrayListX;
import static top.zelius.ui.clickgui.EditHudPositionScreen.ArrayListY;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;

import top.zelius.Tempu;
import top.zelius.ui.clickgui.tempu.ClickGUI;
import top.zelius.utils.pos.PositionUtil;

public class HudConfig {
  private final File configFile;
  private final File configDir;
  private final String fileName = "config";
  private final String clickGuiWin = "clickgui:win:";
  private final String activeConfig = "config:active:";

  public HudConfig() {
    configDir = new File(mc.mcDataDir, "Tempu");
    if (!configDir.exists()) {
      configDir.mkdir();
    }

    configFile = new File(configDir, fileName);
    if (!configFile.exists()) {
      try {
        configFile.createNewFile();
      } catch (IOException e) {
        e.printStackTrace();
      }
    }
  }

  public void saveHud() {
    List<String> config = new ArrayList<>();
    ClickGUI gui = Tempu.instance.getTempuGui();
    config.add(clickGuiWin + gui.getWinX() + "~" + gui.getWinY() + "~" + gui.getSelected());
    config.add(activeConfig + Tempu.instance.getConfigManager().getConfig().getName());
    config.add(ArrayListX + PositionUtil.getArrayListX());
    config.add(ArrayListY + PositionUtil.getArrayListY());

    try (PrintWriter writer = new PrintWriter(configFile)) {
      for (String line : config) {
        writer.println(line);
      }
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  public void applyHud() {
    List<String> config = parseConfigFile();
    Map<String, Action> cfg = new HashMap<>();
    cfg.put(clickGuiWin, this::loadClickGuiWindow);
    cfg.put(activeConfig, name -> Tempu.instance.getConfigManager().selectByName(name.trim()));
    cfg.put(ArrayListX, hudX -> PositionUtil.setArrayListX(Integer.parseInt(hudX.trim())));
    cfg.put(ArrayListY, hudY -> PositionUtil.setArrayListY(Integer.parseInt(hudY.trim())));

    for (String line : config) {
      for (Map.Entry<String, Action> entry : cfg.entrySet()) {
        if (line.startsWith(entry.getKey())) {
          try {
            entry.getValue().apply(line.substring(entry.getKey().length()));
          } catch (RuntimeException e) {
            // linea corrupta: se ignora y se siguen cargando las demas
          }
          break;
        }
      }
    }
  }

  private List<String> parseConfigFile() {
    List<String> configFileContents = new ArrayList<>();

    try (Scanner reader = new Scanner(configFile)) {
      while (reader.hasNextLine()) {
        configFileContents.add(reader.nextLine());
      }
    } catch (FileNotFoundException e) {
      e.printStackTrace();
    }

    return configFileContents;
  }

  private void loadClickGuiWindow(String value) {
    String[] parts = value.split("~");
    if (parts.length >= 3) {
      Tempu.instance.getTempuGui().restoreState(Integer.parseInt(parts[0].trim()), Integer.parseInt(parts[1].trim()),
          Integer.parseInt(parts[2].trim()));
    }
  }

  @FunctionalInterface
  public interface Action {
    void apply(String value);
  }

}
