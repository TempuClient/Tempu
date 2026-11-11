package top.zelius.module.impl.visuals;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.GLU;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.render.RenderEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;
import top.zelius.utils.player.PlayerUtil;
import net.minecraft.block.Block;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.init.Blocks;
import net.minecraft.util.BlockPos;

@ModuleInfo(name = "DragonEggTracer", category = Category.Visuals)
public class DragonEggTracer extends Module {

  private final SliderValue range = new SliderValue("Range", 48.0, 8.0, 256.0, 1.0);
  private final SliderValue lineWidth = new SliderValue("Line Width", 1.5, 0.5, 5.0, 0.1);
  private final BooleanValue showDistance = new BooleanValue("Show Distance", true);

  private final List<BlockPos> eggs = new ArrayList<>();
  private int tickCounter = 0;

  public DragonEggTracer() {
    this.registerSetting(range, lineWidth, showDistance);
  }

  @EventLink
  public void onRender(RenderEvent e) {
    if (!PlayerUtil.inGame() || mc.thePlayer == null || mc.theWorld == null)
      return;
    if (!e.is3D())
      return;

    if (tickCounter++ % 10 == 0) {
      refreshEggs();
    }
    if (eggs.isEmpty())
      return;

    List<double[]> screenTargets = new ArrayList<>();
    for (BlockPos pos : eggs) {
      double[] s = worldToScreen(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
      if (s != null) {
        screenTargets.add(new double[] { s[0], s[1], pos.getX(), pos.getY(), pos.getZ() });
      }
    }
    if (screenTargets.isEmpty())
      return;

    ScaledResolution sr = new ScaledResolution(mc);
    float cx = sr.getScaledWidth() / 2f;
    float cy = sr.getScaledHeight() / 2f;

    GL11.glMatrixMode(GL11.GL_PROJECTION);
    GL11.glPushMatrix();
    GL11.glLoadIdentity();
    GL11.glOrtho(0, sr.getScaledWidth(), sr.getScaledHeight(), 0, -1, 1);
    GL11.glMatrixMode(GL11.GL_MODELVIEW);
    GL11.glPushMatrix();
    GL11.glLoadIdentity();

    GL11.glEnable(GL11.GL_BLEND);
    GL11.glDisable(GL11.GL_TEXTURE_2D);
    GL11.glDisable(GL11.GL_DEPTH_TEST);
    GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
    GL11.glEnable(GL11.GL_LINE_SMOOTH);
    GL11.glLineWidth(lineWidth.getInputToFloat());
    GlStateManager.color(1f, 1f, 1f, 1f);

    int color = Theme.getMainColor().getRGB();
    float a = Math.max(1, (color >> 24) & 0xFF) / 255f;
    float r = ((color >> 16) & 0xFF) / 255f;
    float g = ((color >> 8) & 0xFF) / 255f;
    float b = (color & 0xFF) / 255f;
    GL11.glColor4f(r, g, b, a);

    GL11.glBegin(GL11.GL_LINES);
    for (double[] t : screenTargets) {
      GL11.glVertex2d(cx, cy);
      GL11.glVertex2d(t[0], t[1]);
    }
    GL11.glEnd();

    if (showDistance.isToggled()) {
      GL11.glEnable(GL11.GL_TEXTURE_2D);
      for (double[] t : screenTargets) {
        double dist = mc.thePlayer.getDistance(t[2] + 0.5, t[3] + 0.5, t[4] + 0.5);
        String text = String.format("%.1fm", dist);
        mc.fontRendererObj.drawStringWithShadow(text, (float) t[0] + 3, (float) t[1] - 3, color);
      }
      GL11.glDisable(GL11.GL_TEXTURE_2D);
    }

    GL11.glDisable(GL11.GL_LINE_SMOOTH);
    GL11.glEnable(GL11.GL_DEPTH_TEST);
    GL11.glEnable(GL11.GL_TEXTURE_2D);
    GL11.glDisable(GL11.GL_BLEND);
    GlStateManager.color(1f, 1f, 1f, 1f);

    GL11.glMatrixMode(GL11.GL_MODELVIEW);
    GL11.glPopMatrix();
    GL11.glMatrixMode(GL11.GL_PROJECTION);
    GL11.glPopMatrix();
  }

  private void refreshEggs() {
    eggs.clear();
    int r = (int) Math.ceil(range.getInput());
    int px = (int) Math.floor(mc.thePlayer.posX);
    int py = (int) Math.floor(mc.thePlayer.posY);
    int pz = (int) Math.floor(mc.thePlayer.posZ);

    for (int x = -r; x <= r; x++) {
      for (int z = -r; z <= r; z++) {
        for (int y = -r; y <= r; y++) {
          int bx = px + x, by = py + y, bz = pz + z;
          if (by < 0 || by > 255)
            continue;

          BlockPos pos = new BlockPos(bx, by, bz);
          if (!mc.theWorld.isBlockLoaded(pos))
            continue;

          Block block = mc.theWorld.getBlockState(pos).getBlock();
          if (block == Blocks.dragon_egg) {
            double dist = mc.thePlayer.getDistance(bx + 0.5, by + 0.5, bz + 0.5);
            if (dist <= range.getInput())
              eggs.add(pos);
          }
        }
      }
    }
  }

  private double[] worldToScreen(double x, double y, double z) {
    double camX = mc.getRenderManager().viewerPosX;
    double camY = mc.getRenderManager().viewerPosY;
    double camZ = mc.getRenderManager().viewerPosZ;

    double dx = x - camX, dy = y - camY, dz = z - camZ;

    double yawRad = Math.toRadians(mc.thePlayer.rotationYaw);
    double pitchRad = Math.toRadians(mc.thePlayer.rotationPitch);
    double fx = -Math.sin(yawRad) * Math.cos(pitchRad);
    double fy = -Math.sin(pitchRad);
    double fz = Math.cos(yawRad) * Math.cos(pitchRad);
    if (dx * fx + dy * fy + dz * fz <= 0.0)
      return null;

    FloatBuffer modelview = BufferUtils.createFloatBuffer(16);
    FloatBuffer projection = BufferUtils.createFloatBuffer(16);
    IntBuffer viewport = BufferUtils.createIntBuffer(16);
    GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelview);
    GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
    GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);

    FloatBuffer screen = BufferUtils.createFloatBuffer(3);
    if (!GLU.gluProject((float) dx, (float) dy, (float) dz,
        modelview, projection, viewport, screen)) {
      return null;
    }

    ScaledResolution sr = new ScaledResolution(mc);
    float scaleW = (float) sr.getScaledWidth() / mc.displayWidth;
    float scaleH = (float) sr.getScaledHeight() / mc.displayHeight;

    return new double[] {
        screen.get(0) * scaleW,
        sr.getScaledHeight() - screen.get(1) * scaleH
    };
  }
}
