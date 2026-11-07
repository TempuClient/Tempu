package top.zelius.module.impl.visuals;

import org.lwjgl.input.Keyboard;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.move.PreMotionEvent;
import top.zelius.event.impl.render.RenderEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.utils.client.RenderUtil;
import net.minecraft.client.entity.EntityOtherPlayerMP;

@ModuleInfo(name = "Freecam", category = Category.Visuals)
public class Freecam extends Module {

  private SliderValue speed = new SliderValue("Speed", 2.5, 0.5, 10.0, 0.5);
  private BooleanValue disableOnDamage = new BooleanValue("Disable on Damage", true);
  private BooleanValue showArm = new BooleanValue("Show Arm", false);
  private BooleanValue allowDigging = new BooleanValue("Allow Digging", false);
  private BooleanValue allowInteracting = new BooleanValue("Allow Interacting", false);
  private BooleanValue allowPlacing = new BooleanValue("Allow Placing", false);

  public static EntityOtherPlayerMP freeEntity = null;
  private int[] lcc = new int[] { Integer.MAX_VALUE, 0 };
  private float[] sAng = new float[] { 0.0F, 0.0F };

  public Freecam() {
    this.registerSetting(speed, disableOnDamage, showArm, allowDigging, allowInteracting, allowPlacing);
  }

  @Override
  public void onEnable() {
    if (!mc.thePlayer.onGround) {
      this.toggle(); // falla silenciosamente si está en el aire (como el original)
      return;
    }

    freeEntity = new EntityOtherPlayerMP(mc.theWorld, mc.thePlayer.getGameProfile());
    freeEntity.copyLocationAndAnglesFrom(mc.thePlayer);
    this.sAng[0] = freeEntity.rotationYawHead = mc.thePlayer.rotationYawHead;
    this.sAng[1] = mc.thePlayer.rotationPitch;
    freeEntity.setVelocity(0.0D, 0.0D, 0.0D);
    freeEntity.setInvisible(true);
    mc.theWorld.addEntityToWorld(-8008, freeEntity);
    mc.setRenderViewEntity(freeEntity);
  }

  @Override
  public void onDisable() {
    if (freeEntity != null) {
      mc.setRenderViewEntity(mc.thePlayer);
      mc.thePlayer.rotationYaw = mc.thePlayer.rotationYawHead = this.sAng[0];
      mc.thePlayer.rotationPitch = this.sAng[1];
      mc.theWorld.removeEntity(freeEntity);
      freeEntity = null;
    }

    this.lcc = new int[] { Integer.MAX_VALUE, 0 };
    int x = mc.thePlayer.chunkCoordX;
    int z = mc.thePlayer.chunkCoordZ;

    for (int x2 = -1; x2 <= 1; ++x2) {
      for (int z2 = -1; z2 <= 1; ++z2) {
        int a = x + x2;
        int b = z + z2;
        mc.theWorld.markBlockRangeForRenderUpdate(a * 16, 0, b * 16, a * 16 + 15, 256, b * 16 + 15);
      }
    }
  }

  @EventLink
  public void onPreMotion(PreMotionEvent e) {
    if (freeEntity == null)
      return;

    if (disableOnDamage.isToggled() && mc.thePlayer.hurtTime != 0) {
      this.toggle();
      return;
    }

    mc.thePlayer.setSprinting(false);
    mc.thePlayer.moveForward = 0.0F;
    mc.thePlayer.moveStrafing = 0.0F;

    freeEntity.rotationYaw = freeEntity.rotationYawHead = mc.thePlayer.rotationYaw;
    freeEntity.rotationPitch = mc.thePlayer.rotationPitch;

    double s = 0.215D * speed.getInput();
    double rad, dx, dz;

    if (Keyboard.isKeyDown(mc.gameSettings.keyBindForward.getKeyCode())) {
      rad = (double) freeEntity.rotationYawHead * 0.017453292519943295D;
      dx = -1.0D * Math.sin(rad) * s;
      dz = Math.cos(rad) * s;
      freeEntity.posX += dx;
      freeEntity.posZ += dz;
    }

    if (Keyboard.isKeyDown(mc.gameSettings.keyBindBack.getKeyCode())) {
      rad = (double) freeEntity.rotationYawHead * 0.017453292519943295D;
      dx = -1.0D * Math.sin(rad) * s;
      dz = Math.cos(rad) * s;
      freeEntity.posX -= dx;
      freeEntity.posZ -= dz;
    }

    if (Keyboard.isKeyDown(mc.gameSettings.keyBindLeft.getKeyCode())) {
      rad = (double) (freeEntity.rotationYawHead - 90.0F) * 0.017453292519943295D;
      dx = -1.0D * Math.sin(rad) * s;
      dz = Math.cos(rad) * s;
      freeEntity.posX += dx;
      freeEntity.posZ += dz;
    }

    if (Keyboard.isKeyDown(mc.gameSettings.keyBindRight.getKeyCode())) {
      rad = (double) (freeEntity.rotationYawHead + 90.0F) * 0.017453292519943295D;
      dx = -1.0D * Math.sin(rad) * s;
      dz = Math.cos(rad) * s;
      freeEntity.posX += dx;
      freeEntity.posZ += dz;
    }

    if (Keyboard.isKeyDown(mc.gameSettings.keyBindJump.getKeyCode())) {
      freeEntity.posY += 0.93D * s;
    }
    if (Keyboard.isKeyDown(mc.gameSettings.keyBindSneak.getKeyCode())) {
      freeEntity.posY -= 0.93D * s;
    }

    mc.thePlayer.setSneaking(false);

    if (this.lcc[0] != Integer.MAX_VALUE
        && (this.lcc[0] != freeEntity.chunkCoordX || this.lcc[1] != freeEntity.chunkCoordZ)) {
      int x = freeEntity.chunkCoordX;
      int z = freeEntity.chunkCoordZ;
      mc.theWorld.markBlockRangeForRenderUpdate(x * 16, 0, z * 16, x * 16 + 15, 256, z * 16 + 15);
    }
    this.lcc[0] = freeEntity.chunkCoordX;
    this.lcc[1] = freeEntity.chunkCoordZ;
  }

  @EventLink
  public void onRender(RenderEvent e) {
    if (!e.is3D() || freeEntity == null)
      return;

    if (!showArm.isToggled()) {
      mc.thePlayer.renderArmPitch = mc.thePlayer.prevRenderArmPitch = 700.0F;
    }

    RenderUtil.drawBoxAroundEntity(mc.thePlayer, 1, 0.0D, 0.0D, 0x00FF00, false); // 3D
    RenderUtil.drawBoxAroundEntity(mc.thePlayer, 3, 0.0D, 0.0D, 0x00FF00, false); // 2D
  }
}
