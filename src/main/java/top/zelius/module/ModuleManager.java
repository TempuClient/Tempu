package top.zelius.module;

import static top.zelius.utils.MinecraftHolder.mc;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.combat.*;
import top.zelius.module.impl.exploit.*;
import top.zelius.module.impl.other.*;
import top.zelius.module.impl.player.*;
import top.zelius.module.impl.visuals.*;
import net.minecraft.client.gui.FontRenderer;

public class ModuleManager {

  private final List<Module> modules = new ArrayList<>();

  public ModuleManager() {
    addModule(
        // combat
        new AutoClick(),
        new AimAssist(),
        new AutoBlock(),
        new AutoRefill(),
        new AutoGHead(),
        new JumpReset(),
        new KeepSprint(),
        new Criticals(),
        new BlockHit(),
        new Reach(),
        new WTap(),
        new Velocity(),

        // exploit
        new ChatBypass(),
        new PingSpoof(),
        new TimerRange(),
        new Timer(),
        new FakeLag(),
        new BackTrack(),

        // other
        new Autoplay(),
        new AutoLeave(),
        new AutoTool(),
        new MidClick(),
        new Inventory(),
        new PitBot(),
        new QuickMaths(),

        // player
        new InvManager(),
        new Stealer(),
        new FastPlace(),
        new LegitScaffold(),
        new FastBreak(),
        new Sprint(),
        new Blink(),
        new NoSlow(),
        new NoFall(),

        // visuals
        new Ambience(),
        new Fullbright(),
        new FreeLook(),
        new Freecam(),
        new ClickGui(),
        new HUD(),
        new CpsDisplay(),
        new Trajectories(),
        new Nametags(),
        new ESP(),
        new DragonEggTracer(),

        //
        new Tweaks()

    );
  }

  public void addModule(Module... s) {
    modules.addAll(Arrays.asList(s));
  }

  public Module getModule(String name) {
    return modules.stream().filter(module -> module.getModuleInfo().name().equalsIgnoreCase(name)).findFirst()
        .orElse(null);
  }

  public Module getModule(Class<? extends Module> clazz) {
    return modules.stream().filter(module -> module.getClass().equals(clazz)).findFirst().orElse(null);
  }

  public List<Module> getModule() {
    return modules;
  }

  public List<Module> getModule(Class<?>[] classes) {
    return modules.stream().filter(module -> Arrays.stream(classes).anyMatch(clazz -> module.getClass().equals(clazz)))
        .collect(Collectors.toList());
  }

  public List<Module> getCategory(Category category) {
    return modules.stream().filter(module -> module.getModuleInfo().category().equals(category))
        .collect(Collectors.toList());
  }

  public void sort() {
    HUD hud = (HUD) getModule(HUD.class);
    modules.sort(Comparator.comparingInt((Module module) -> listedWidth(module, hud.suffix.isToggled())).reversed());
  }

  private int listedWidth(Module module, boolean withSuffix) {
    return mc.fontRendererObj.getStringWidth(module.getModuleInfo().name() + (withSuffix ? module.getSuffix() : ""));
  }

  public int getLongestActiveModule(FontRenderer fontRenderer) {
    return modules.stream().filter(Module::isEnabled)
        .mapToInt(module -> fontRenderer.getStringWidth(module.getModuleInfo().name())).max().orElse(0);
  }

  public int getBoxHeight(FontRenderer fontRenderer, int margin) {
    return modules.stream().filter(Module::isEnabled).mapToInt(module -> fontRenderer.FONT_HEIGHT + margin).sum();
  }

  public int numberOfModules() {
    return modules.size();
  }

}
