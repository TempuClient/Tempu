package top.zelius.module.impl.player;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.move.PreUpdateEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.SliderValue;

@ModuleInfo(name = "FastBreak", category = Category.Player)
public class FastBreak extends Module {
    private final SliderValue speed = new SliderValue("Speed", 50, 0, 100, 1);

    public FastBreak() {
    	this.registerSetting(speed);
    }
    
	@EventLink
	public void onPreUpdate(PreUpdateEvent event) {
        mc.playerController.blockHitDelay = 0;
        
        if (mc.playerController.curBlockDamageMP > 1 - speed.getInput() / 100f && mc.playerController.curBlockDamageMP < 0.99f) {
            mc.playerController.curBlockDamageMP = 0.99f;
        }
	}

}
