package top.zelius.config;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

import top.zelius.Tempu;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.other.SelfDestruct;
import top.zelius.module.impl.visuals.ClickGui;
import top.zelius.utils.Loona;

public class ConfigManager implements Loona {
  public final File configDirectory = new File(mc.mcDataDir + File.separator + "Tempu" + File.separator + "configs");

  private Config config;
  private final ArrayList<Config> configs = new ArrayList<>();
  /** Modulos que estaban activados en la sesion anterior; se activan al entrar a un mundo. */
  private final List<Module> pendingEnable = new ArrayList<>();

  public ConfigManager() {
    if (!configDirectory.isDirectory()) {
      configDirectory.mkdirs();
    }

    File defaultFile = new File(configDirectory, "default.json");
    boolean fresh = !defaultFile.exists();
    this.config = new Config(defaultFile);
    if (fresh) {
      save();
    }
    discoverConfigs();
  }

  private boolean isOutdated(File file) {
    JsonParser jsonParser = new JsonParser();
    try (FileReader reader = new FileReader(file)) {
      JsonElement jsonElement = jsonParser.parse(reader);

      return !jsonElement.isJsonObject();
    } catch (IOException | JsonSyntaxException e) {
      e.printStackTrace();
      return true;
    }
  }

  public void discoverConfigs() {
    configs.clear();
    File[] files = configDirectory.listFiles();
    if (files == null) {
      return;
    }

    for (File file : files) {
      if (file.getName().endsWith(".json") && !isOutdated(file)) {
        configs.add(new Config(file));
      }
    }
  }

  public Config getConfig() {
    return config;
  }

  /** Marca como activa la config con ese nombre (sin aplicarla). Si no existe se queda la actual. */
  public void selectByName(String name) {
    if (name == null || name.isEmpty()) {
      return;
    }
    for (Config c : getConfigs()) {
      if (c.getName().equalsIgnoreCase(name)) {
        this.config = c;
        return;
      }
    }
  }

  /** Estados que no deben restaurarse al reiniciar (abririan la GUI / ejecutarian SelfDestruct). */
  private static boolean isTransient(Module module) {
    return module instanceof ClickGui || module instanceof SelfDestruct;
  }

  public synchronized void save() {
    JsonObject data = new JsonObject();
    JsonObject modules = new JsonObject();
    for (Module module : Tempu.instance.getModuleManager().getModule()) {
      JsonObject json = module.getConfigAsJson();
      if (isTransient(module)) {
        json.addProperty("enabled", false);
      }
      modules.add(module.getModuleInfo().name(), json);
    }
    data.add("modules", modules);

    config.save(data);
  }

  /**
   * Carga la config activa al iniciar el juego. Teclas y ajustes se aplican en el acto; los modulos
   * que estaban activados se encolan y se encienden al entrar a un mundo (muchos necesitan jugador).
   */
  public void loadOnStartup() {
    pendingEnable.clear();
    JsonObject modules = modulesOf(config);
    if (modules == null) {
      return;
    }

    for (Module module : Tempu.instance.getModuleManager().getModule()) {
      JsonElement entry = modules.get(module.getModuleInfo().name());
      if (entry == null || !entry.isJsonObject()) {
        continue;
      }
      JsonObject data = entry.getAsJsonObject();
      module.applyConfigFromJson(data, false);

      JsonElement enabled = data.get("enabled");
      if (!isTransient(module) && enabled != null && enabled.isJsonPrimitive() && enabled.getAsBoolean()) {
        pendingEnable.add(module);
      }
    }
  }

  /** Se llama cada tick: enciende los modulos pendientes en cuanto hay un mundo cargado. */
  public void applyPendingEnabled() {
    if (pendingEnable.isEmpty() || mc.thePlayer == null || mc.theWorld == null) {
      return;
    }
    List<Module> toEnable = new ArrayList<>(pendingEnable);
    pendingEnable.clear();
    for (Module module : toEnable) {
      if (!module.isEnabled()) {
        try {
          module.enable();
        } catch (RuntimeException e) {
          e.printStackTrace();
        }
      }
    }
  }

  private static JsonObject modulesOf(Config config) {
    JsonObject root = config.getData();
    if (root == null || !root.has("modules") || !root.get("modules").isJsonObject()) {
      return null;
    }
    return root.getAsJsonObject("modules");
  }

  public void setConfig(Config config) {
    JsonObject data = modulesOf(config);
    if (data == null) {
      return;
    }

    this.config = config;
    pendingEnable.clear();
    for (Module module : new ArrayList<>(Tempu.instance.getModuleManager().getModule())) {
      JsonElement entry = data.get(module.getModuleInfo().name());
      if (entry != null && entry.isJsonObject()) {
        module.applyConfigFromJson(entry.getAsJsonObject());
      } else {
        module.resetToDefaults();
      }
    }
  }

  public ArrayList<Config> getConfigs() {
    discoverConfigs();
    return configs;
  }

  public void copyConfig(Config config, String s) {
    File file = new File(configDirectory, s);
    Config newConfig = new Config(file);
    newConfig.save(Objects.requireNonNull(config.getData()));
  }

  public void resetConfig() {
    for (Module module : Tempu.instance.getModuleManager().getModule())
      module.resetToDefaults();
    save();
  }

  public void deleteConfig(Config config) {
    config.file.delete();
    if (config.getName().equals(this.config.getName())) {
      discoverConfigs();
      if (this.configs.isEmpty()) {
        // se apunta a un default nuevo antes de resetear, para no recrear el archivo borrado
        this.config = new Config(new File(configDirectory, "default.json"));
        this.resetConfig();
      } else {
        this.config = this.configs.get(0);
        this.save();
      }
    }
  }
}
