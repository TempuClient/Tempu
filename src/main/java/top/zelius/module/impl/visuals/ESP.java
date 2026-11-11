package top.zelius.module.impl.visuals;

import java.awt.Color;
import net.minecraft.client.network.NetworkPlayerInfo;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.render.RenderEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.ModeValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.ui.clickgui.tempu.impl.api.Theme;
import top.zelius.utils.client.RenderUtil;
import top.zelius.utils.player.PlayerUtil;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.tileentity.TileEntityEnderChest;

@ModuleInfo(name = "ESP", category = Category.Visuals)
public class ESP extends Module {

  private ModeValue boxMode = new ModeValue("Box Mode", "2D", "2D", "3D", "Health");
  private ModeValue renderMode = new ModeValue("Render Mode", "Player", "Player", "Chest", "Both");
  private BooleanValue enablePlayerColor = new BooleanValue("Enable Player Color", false);
  private SliderValue playerColorHSB = new SliderValue("Player Color [H/S/B]", 0, 0, 350, 10);
  private BooleanValue enableChestColor = new BooleanValue("Enable Chest Color", false);
  private SliderValue chestColorHSB = new SliderValue("Chest Color [H/S/B]", 0, 0, 350, 10);
  private BooleanValue checkInvisibility = new BooleanValue("Check Invisibility", true);
  private BooleanValue checkTeams = new BooleanValue("Check Teams", true);
  private BooleanValue disableIfChestOpened = new BooleanValue("Disable if Chest Opened", false);

  public ESP() {
    this.registerSetting(boxMode, renderMode, enablePlayerColor, playerColorHSB, enableChestColor, chestColorHSB,
        checkInvisibility, checkTeams, disableIfChestOpened);
  }

  @EventLink
  public void onRender(RenderEvent e) {
    if (PlayerUtil.inGame() && e.is3D()) {
      int playerColorRGB = enablePlayerColor.isToggled()
          ? Color.getHSBColor((playerColorHSB.getInputToFloat() % 360) / 360.0f, 1.0f, 1.0f).getRGB()
          : Theme.getMainColor().getRGB();
      int chestColorRGB = enableChestColor.isToggled()
          ? Color.getHSBColor((chestColorHSB.getInputToFloat() % 360) / 360.0f, 1.0f, 1.0f).getRGB()
          : Theme.getMainColor().getRGB();

      if (renderMode.is("Player") || renderMode.is("Both")) {
        for (EntityPlayer player : mc.theWorld.playerEntities) {
          if (isInvalidPlayer(player))
            continue;
          if (!(checkInvisibility.isToggled() || !player.isInvisible()))
            continue;

          int renderColor = playerColorRGB;
          if (checkTeams.isToggled()) {
            int armorColor = getColor(player.getCurrentArmor(2));
            if (armorColor > 0) {
              renderColor = armorColor;
            }
          }
          renderPlayer(player, renderColor);
        }
      }

      if (renderMode.is("Chest") || renderMode.is("Both")) {
        for (TileEntity te : mc.theWorld.loadedTileEntityList) {
          if (te instanceof TileEntityChest || te instanceof TileEntityEnderChest) {
            if (disableIfChestOpened.isToggled() && ((TileEntityChest) te).lidAngle > 0.0f)
              continue;

            RenderUtil.drawChestBox(te.getPos(), chestColorRGB, true);
          }
        }
      }
    }
  }

  private int getColor(ItemStack stack) {
    if (stack == null)
      return -1;
    NBTTagCompound tag = stack.getTagCompound();
    if (tag != null) {
      NBTTagCompound nbt = tag.getCompoundTag("display");
      if (nbt != null && nbt.hasKey("color", 3)) {
        return nbt.getInteger("color");
      }
    }
    return -2;
  }

  private void renderPlayer(Entity target, int rgb) {
    switch (boxMode.getMode()) {
      case "3D":
        RenderUtil.drawBoxAroundEntity(target, 1, 0.0D, 0.0D, rgb, false);
        break;
      case "2D":
        RenderUtil.drawBoxAroundEntity(target, 3, 0.0D, 0.0D, rgb, false);
        break;
      case "Health":
        RenderUtil.drawBoxAroundEntity(target, 4, 0.0D, 0.0D, rgb, false);
        break;
    }
  }

  private boolean isInvalidPlayer(EntityPlayer player) {
    if (player == null || player == mc.thePlayer)
      return true;

    if (player.isDead)
      return true;
    if (!player.isEntityAlive())
      return true;
    if (player.getHealth() <= 0.0F)
      return true;
    if (player.deathTime > 0)
      return true;

    if (player.isPlayerSleeping())
      return true;

    NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(player.getUniqueID());
    if (info == null)
      return true;

    return false;
  }
}
