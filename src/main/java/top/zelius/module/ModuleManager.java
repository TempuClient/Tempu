package top.zelius.module;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import top.zelius.Tempu;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.combat.*;
import top.zelius.module.impl.exploit.*;
import top.zelius.module.impl.other.*;
import top.zelius.module.impl.player.*;
import top.zelius.module.impl.visuals.*;
import top.zelius.utils.Loona;
import net.minecraft.client.gui.FontRenderer;

public class ModuleManager implements Loona {

  private final List<Module> modules = new ArrayList<>();
  private boolean initialized = false;

  public ModuleManager() {
    if (initialized)
      return;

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
        new SelfDestruct(),
        new MidClick(),
        new Inventory(),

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
    initialized = true;
  }

  public void addModule(Module... s) {
    modules.addAll(Arrays.asList(s));
  }

  public Module getModule(String name) {
    return initialized
        ? modules.stream().filter(module -> module.getModuleInfo().name().equalsIgnoreCase(name)).findFirst()
            .orElse(null)
        : null;
  }

  public Module getModule(Class<? extends Module> clazz) {
    return initialized ? modules.stream().filter(module -> module.getClass().equals(clazz)).findFirst().orElse(null)
        : null;
  }

  public List<Module> getModule() {
    return modules;
  }

  public List<Module> getModule(Class<?>[] classes) {
    return initialized
        ? modules.stream().filter(module -> Arrays.stream(classes).anyMatch(clazz -> module.getClass().equals(clazz)))
            .collect(Collectors.toList())
        : Collections.emptyList();
  }

  public List<Module> getCategory(Category category) {
    return initialized ? modules.stream().filter(module -> module.getModuleInfo().category().equals(category))
        .collect(Collectors.toList()) : Collections.emptyList();
  }

  public void sort() {
    HUD hud = (HUD) Tempu.instance.getModuleManager().getModule(HUD.class);
    modules.sort((o1,
        o2) -> mc.fontRendererObj
            .getStringWidth(o2.getModuleInfo().name() + (hud.suffix.isToggled() ? o2.getSuffix() : ""))
            - mc.fontRendererObj
                .getStringWidth(o1.getModuleInfo().name() + (hud.suffix.isToggled() ? o1.getSuffix() : "")));
  }

  public int getLongestActiveModule(FontRenderer fontRenderer) {
    return initialized
        ? modules.stream().filter(Module::isEnabled)
            .mapToInt(module -> fontRenderer.getStringWidth(module.getModuleInfo().name())).max().orElse(0)
        : 0;
  }

  public int getBoxHeight(FontRenderer fontRenderer, int margin) {
    return initialized
        ? modules.stream().filter(Module::isEnabled).mapToInt(module -> fontRenderer.FONT_HEIGHT + margin).sum()
        : 0;
  }

  public int numberOfModules() {
    return modules.size();
  }

}
