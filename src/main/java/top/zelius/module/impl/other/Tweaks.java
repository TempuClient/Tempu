package top.zelius.module.impl.other;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.other.GameEvent;
import top.zelius.event.impl.player.TickEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.BooleanValue;
import net.minecraft.util.MovingObjectPosition;

@ModuleInfo(name = "Tweaks", category = Category.Other)
public class Tweaks extends Module {
	private BooleanValue noClickDelay = new BooleanValue("No Click Delay", true);
	private BooleanValue noJumpDelay = new BooleanValue("No Jump Delay", true);
	public BooleanValue noHurtCam = new BooleanValue("No Hurt Cam", true);
	public BooleanValue noScoreboard = new BooleanValue("No Scoreboard", false);
	public BooleanValue noBossBar = new BooleanValue("No Boss Bar", false);

	public Tweaks() {
		this.registerSetting(noClickDelay, noJumpDelay, noHurtCam, noScoreboard, noBossBar);
	}

	@EventLink
	public void onClick(GameEvent e) {
		if (noClickDelay.isToggled() && this.isEnabled()) {
			if (mc.objectMouseOver.typeOfHit == MovingObjectPosition.MovingObjectType.ENTITY) {
				mc.leftClickCounter = 0;
			}
		}
	}

	@EventLink
	public void onJump(TickEvent e) {
		if (noJumpDelay.isToggled() && this.isEnabled()) {
			mc.thePlayer.jumpTicks = 0;
		}
	}
}
