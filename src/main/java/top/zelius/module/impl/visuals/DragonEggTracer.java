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
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;

@ModuleInfo(name = "DragonEggTracer", category = Category.Visuals)
public class DragonEggTracer extends Module {

  private static final long SCAN_INTERVAL_MS = 1000L;

  private static final int EGG_ID = Block.getIdFromBlock(Blocks.dragon_egg);

  private final SliderValue range = new SliderValue("Range", 48.0, 8.0, 256.0, 1.0);
  private final SliderValue lineWidth = new SliderValue("Line Width", 1.5, 0.5, 5.0, 0.1);
  private final BooleanValue showDistance = new BooleanValue("Show Distance", true);

  private final List<BlockPos> eggs = new ArrayList<>();
  private long lastScan = 0L;

  private final FloatBuffer modelview = BufferUtils.createFloatBuffer(16);
  private final FloatBuffer projection = BufferUtils.createFloatBuffer(16);
  private final IntBuffer viewport = BufferUtils.createIntBuffer(16);
  private final FloatBuffer screen = BufferUtils.createFloatBuffer(3);

  private double[] sx = new double[16];
  private double[] sy = new double[16];
  private double[] sd = new double[16];

  public DragonEggTracer() {
    this.registerSetting(range, lineWidth, showDistance);
  }

  @Override
  public void onEnable() {
    eggs.clear();
    lastScan = 0L;
  }

  @EventLink
  public void onRender(RenderEvent e) {
    if (!e.is3D() || !PlayerUtil.inGame() || mc.thePlayer == null || mc.theWorld == null)
      return;

    long now = System.currentTimeMillis();
    if (now - lastScan >= SCAN_INTERVAL_MS) {
      lastScan = now;
      refreshEggs();
    }
    if (eggs.isEmpty())
      return;

    modelview.clear();
    projection.clear();
    viewport.clear();
    GL11.glGetFloat(GL11.GL_MODELVIEW_MATRIX, modelview);
    GL11.glGetFloat(GL11.GL_PROJECTION_MATRIX, projection);
    GL11.glGetInteger(GL11.GL_VIEWPORT, viewport);

    ScaledResolution sr = new ScaledResolution(mc);
    float scaleW = (float) sr.getScaledWidth() / mc.displayWidth;
    float scaleH = (float) sr.getScaledHeight() / mc.displayHeight;

    double camX = mc.getRenderManager().viewerPosX;
    double camY = mc.getRenderManager().viewerPosY;
    double camZ = mc.getRenderManager().viewerPosZ;

    double yawRad = Math.toRadians(mc.thePlayer.rotationYaw);
    double pitchRad = Math.toRadians(mc.thePlayer.rotationPitch);
    double cosP = Math.cos(pitchRad);
    double fx = -Math.sin(yawRad) * cosP;
    double fy = -Math.sin(pitchRad);
    double fz = Math.cos(yawRad) * cosP;

    if (sx.length < eggs.size()) {
      int n = eggs.size() + 16;
      sx = new double[n];
      sy = new double[n];
      sd = new double[n];
    }

    int count = 0;
    for (int i = 0; i < eggs.size(); i++) {
      BlockPos pos = eggs.get(i);
      double dx = pos.getX() + 0.5 - camX;
      double dy = pos.getY() + 0.5 - camY;
      double dz = pos.getZ() + 0.5 - camZ;
      if (dx * fx + dy * fy + dz * fz <= 0.0)
        continue;

      screen.clear();
      if (!GLU.gluProject((float) dx, (float) dy, (float) dz, modelview, projection, viewport, screen))
        continue;

      sx[count] = screen.get(0) * scaleW;
      sy[count] = sr.getScaledHeight() - screen.get(1) * scaleH;
      sd[count] = mc.thePlayer.getDistance(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
      count++;
    }
    if (count == 0)
      return;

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

    int color = Theme.getMainColor().getRGB();
    float a = Math.max(1, (color >> 24) & 0xFF) / 255f;
    float r = ((color >> 16) & 0xFF) / 255f;
    float g = ((color >> 8) & 0xFF) / 255f;
    float b = (color & 0xFF) / 255f;
    GL11.glColor4f(r, g, b, a);

    GL11.glBegin(GL11.GL_LINES);
    for (int i = 0; i < count; i++) {
      GL11.glVertex2d(cx, cy);
      GL11.glVertex2d(sx[i], sy[i]);
    }
    GL11.glEnd();

    if (showDistance.isToggled()) {
      GL11.glEnable(GL11.GL_TEXTURE_2D);
      for (int i = 0; i < count; i++) {
        String text = (Math.round(sd[i] * 10.0) / 10.0) + "m";
        mc.fontRendererObj.drawStringWithShadow(text, (float) sx[i] + 3, (float) sy[i] - 3, color);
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

    final double rangeVal = range.getInput();
    final double rangeSq = rangeVal * rangeVal;
    final int px = (int) Math.floor(mc.thePlayer.posX);
    final int pz = (int) Math.floor(mc.thePlayer.posZ);
    final double ppx = mc.thePlayer.posX;
    final double ppy = mc.thePlayer.posY;
    final double ppz = mc.thePlayer.posZ;
    final int r = (int) Math.ceil(rangeVal);

    final int minCx = (px - r) >> 4, maxCx = (px + r) >> 4;
    final int minCz = (pz - r) >> 4, maxCz = (pz + r) >> 4;

    for (int cx = minCx; cx <= maxCx; cx++) {
      for (int cz = minCz; cz <= maxCz; cz++) {
        if (!mc.theWorld.getChunkProvider().chunkExists(cx, cz))
          continue;

        Chunk chunk = mc.theWorld.getChunkFromChunkCoords(cx, cz);
        ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
        if (sections == null)
          continue;

        for (ExtendedBlockStorage section : sections) {
          if (section == null || section.isEmpty())
            continue;

          int baseY = section.getYLocation();
          if (baseY + 15 < ppy - rangeVal || baseY > ppy + rangeVal)
            continue;

          char[] data = section.getData();
          if (data == null)
            continue;

          for (int i = 0; i < data.length; i++) {
            if ((data[i] >> 4) != EGG_ID)
              continue;

            int bx = (cx << 4) | (i & 15);
            int bz = (cz << 4) | ((i >> 4) & 15);
            int by = baseY + (i >> 8);

            double dx = bx + 0.5 - ppx, dy = by + 0.5 - ppy, dz = bz + 0.5 - ppz;
            if (dx * dx + dy * dy + dz * dz <= rangeSq)
              eggs.add(new BlockPos(bx, by, bz));
          }
        }
      }
    }
  }
}
