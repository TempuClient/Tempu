package top.zelius.module.impl.combat;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.netty.PacketEvent;
import top.zelius.event.impl.player.TickEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.network.play.client.C02PacketUseEntity;

@ModuleInfo(name = "WTap", category = Category.Combat)
public class WTap extends Module {
	
	private boolean reset;
	private int hits;
	
	@EventLink
	public void onSendPacket(PacketEvent event) {
		if (!event.isSend()) return;
		if (event.getPacket() instanceof C02PacketUseEntity) {
			C02PacketUseEntity wrapper = (C02PacketUseEntity) event.getPacket();
			if (wrapper.getAction() == C02PacketUseEntity.Action.ATTACK) {
				EntityPlayer target = (EntityPlayer) wrapper.getEntityFromWorld(mc.theWorld);
				if (target == null) return;
				reset = target.hurtTime >= 6;
				if (!reset) return;
				hits = 0;
			}
		}
	}
	
	@EventLink
	public void onTick(TickEvent event) {
		if (!reset) return;
		if (mc.thePlayer.isSprinting() && mc.thePlayer.movementInput.moveForward > 0) {
			hits++;
			switch (hits) {
			case 2:
				mc.thePlayer.setSprinting(false);
			case 3:
				mc.thePlayer.setSprinting(true);
			}
		}
	}
}
