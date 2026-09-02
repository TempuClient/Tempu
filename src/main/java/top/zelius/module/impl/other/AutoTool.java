package top.zelius.module.impl.other;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.netty.PacketEvent;
import top.zelius.event.impl.render.RenderEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.network.play.client.C02PacketUseEntity;
import net.minecraft.util.MovingObjectPosition;

@ModuleInfo(name = "AutoTool", category = Category.Other)
public class AutoTool extends Module {
	@SuppressWarnings("unused")
	private int prevItem = 0;
	private boolean mining = false;
	private int bestSlot = 0;

	@EventLink
	public void onPacket(PacketEvent event) {
		if (!event.isReceive()) return;
		if (event.getPacket() instanceof C02PacketUseEntity) {
			C02PacketUseEntity wrapper = (C02PacketUseEntity) event.getPacket();
			if (wrapper.getAction() == C02PacketUseEntity.Action.ATTACK)
				mining = false;		
		}
	}

	@EventLink
	public void onRender(RenderEvent e) {
		if (e.is3D()) {
			if (!mc.gameSettings.keyBindUseItem.isKeyDown() && mc.gameSettings.keyBindAttack.isKeyDown()
					&& mc.objectMouseOver != null
					&& mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {

				int bestSpeed = 0;
				bestSlot = -1;

				if (!mining) {
					prevItem = mc.thePlayer.inventory.currentItem;
				}

				Block block = mc.theWorld.getBlockState(mc.objectMouseOver.getBlockPos()).getBlock();

				for (int i = 0; i <= 8; i++) {
					ItemStack item = mc.thePlayer.inventory.getStackInSlot(i);
					if (item == null)
						continue;

					float speed = item.getStrVsBlock(block);

					if (speed > bestSpeed) {
						bestSpeed = (int) speed;
						bestSlot = i;
					}

					if (bestSlot != -1) {
						mc.thePlayer.inventory.currentItem = bestSlot;
					}
				}
				mining = true;
			} else {
				if (mining) {
					mining = false;
				} else {
					prevItem = mc.thePlayer.inventory.currentItem;
				}
			}
		}
	}
}