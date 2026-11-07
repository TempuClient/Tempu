package top.zelius.module.impl.combat;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.move.PreUpdateEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.DoubleSliderValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.utils.CoolDown;
import top.zelius.utils.player.PlayerUtil;

import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemSkull;
import net.minecraft.item.ItemStack;

@ModuleInfo(name = "AutoGHead", category = Category.Combat)
public class AutoGHead extends Module {

  private final DoubleSliderValue delay;
  private final DoubleSliderValue coolDown;
  private final SliderValue health;

  private final CoolDown cd = new CoolDown(1);

  private State state = State.WAITINGTOSWITCH;
  private int originalSlot;

  public AutoGHead() {
    this.registerSetting(
        delay = new DoubleSliderValue("Delay", 50, 100, 0, 200, 1),
        coolDown = new DoubleSliderValue("Cooldown", 1000, 1200, 0, 5000, 1),
        health = new SliderValue("Health", 7, 0, 20, 0.1));
  }

  @EventLink
  public void onPreUpdate(PreUpdateEvent e) {
    if (!PlayerUtil.inGame())
      return;

    if (mc.thePlayer.getAbsorptionAmount() > 0)
      return;

    if (mc.thePlayer.getHealth() >= health.getInput())
      return;

    if (!cd.hasFinished())
      return;

    switch (state) {

      case WAITINGTOSWITCH:
        cd.setCooldown((int) randomValue(delay) / 3);
        break;

      case NONE:
        int slot = getGHeadSlot();

        if (slot == -1)
          return;

        originalSlot = mc.thePlayer.inventory.currentItem;
        mc.thePlayer.inventory.currentItem = slot;

        cd.setCooldown((int) randomValue(delay) / 3);
        break;

      case SWITCHED:
        KeyBinding.onTick(
            mc.gameSettings.keyBindUseItem.getKeyCode());

        cd.setCooldown((int) randomValue(delay) / 3);
        break;

      case SWITCHEDANDCLICKED:
        mc.thePlayer.inventory.currentItem = originalSlot;

        cd.setCooldown((int) randomValue(coolDown));
        break;
    }

    state = state.next();
    cd.start();
  }

  private double randomValue(DoubleSliderValue value) {
    return value.getInputMin()
        + Math.random()
            * (value.getInputMax() - value.getInputMin());
  }

  private int getGHeadSlot() {
    for (int slot = 0; slot <= 8; slot++) {

      ItemStack itemInSlot = mc.thePlayer.inventory.getStackInSlot(slot);

      if (itemInSlot != null
          && itemInSlot.getItem() instanceof ItemSkull) {

        String name = itemInSlot.getDisplayName().toLowerCase();

        if (name.contains("golden")
            && name.contains("head") || name.contains("dorada") && name.contains("cabeza")) {
          return slot;
        }
      }
    }

    return -1;
  }

  private enum State {
    WAITINGTOSWITCH,
    NONE,
    SWITCHED,
    SWITCHEDANDCLICKED;

    private static final State[] VALUES = values();

    public State next() {
      return VALUES[(ordinal() + 1) % VALUES.length];
    }
  }
}
