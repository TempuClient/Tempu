package top.zelius.module.impl.visuals;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.move.PreMotionEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.ModeValue;
import top.zelius.module.setting.impl.SliderValue;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;

@ModuleInfo(name = "Fullbright", category = Category.Visuals)
public class Fullbright extends Module {
	
	private ModeValue mode = new ModeValue("Mode", "Gamma", "Gamma", "Night Vision");
	public BooleanValue confusion = new BooleanValue("Remove confusion effect", true);
	public SliderValue fire = new SliderValue("Fire Alpha", 0.0, 0.0, 1, 0.1);
	private float prevGamma = 0f;

    public Fullbright() {
        this.registerSetting(mode, confusion, fire);
    }
    
    @Override
    public void onEnable() {
        prevGamma = mc.gameSettings.gammaSetting;
    }

    @Override
    public void onDisable() {
        if (prevGamma == 0f) return;
        mc.gameSettings.gammaSetting = prevGamma;
        prevGamma = 0f;
        if (mc.thePlayer != null)
        	mc.thePlayer.removePotionEffectClient(Potion.nightVision.id);
    }
    
    @EventLink
    public void onUpdate(PreMotionEvent e) {
    	if(mode.is("Gamma")) {
			if (mc.gameSettings.gammaSetting <= 10000000f) mc.gameSettings.gammaSetting++;
    	} else if (mode.is("Night Vision")) {
            mc.thePlayer.addPotionEffect(new PotionEffect(Potion.nightVision.id, 1337, 1));
    	} else if (prevGamma != 0f) {
            mc.gameSettings.gammaSetting = prevGamma;
            prevGamma = 0f;
        }
    }
}
