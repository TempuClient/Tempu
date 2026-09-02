package top.zelius.utils.misc;

import java.util.Arrays;
import java.util.List;

import top.zelius.Tempu;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.other.AutoLeave;
import top.zelius.module.impl.other.Autoplay;
import top.zelius.module.impl.other.Inventory;
import top.zelius.module.impl.other.MidClick;
import top.zelius.module.impl.other.Tweaks;
import top.zelius.module.impl.player.Sprint;
import top.zelius.module.impl.visuals.Ambience;
import top.zelius.module.impl.visuals.ClickGui;
import top.zelius.module.impl.visuals.CpsDisplay;
import top.zelius.module.impl.visuals.ESP;
import top.zelius.module.impl.visuals.FreeLook;
import top.zelius.module.impl.visuals.Fullbright;
import top.zelius.module.impl.visuals.HUD;
import top.zelius.module.impl.visuals.Nametags;
import top.zelius.module.impl.visuals.Trajectories;

public class HiddenUtil {
	public static void setVisible(boolean visible) {
	    if (Tempu.instance.getModuleManager() != null) {
	        List<Class<? extends Module>> modules = Arrays.asList(
	        		Tweaks.class,
	        		
	        		Ambience.class,
	        		ClickGui.class,
	        		Fullbright.class,
	        		HUD.class,
	        		Nametags.class,
	        		CpsDisplay.class,
	        		ESP.class,
	        		FreeLook.class,
	        		Fullbright.class,
	        		Nametags.class,
	        		Trajectories.class,
	        		
	        		Sprint.class,
	        		
	        		AutoLeave.class,
	        		Autoplay.class,
	        		Inventory.class,
	        		MidClick.class

	        );

	        List<Module> x = Tempu.instance.getModuleManager().getModule(modules.toArray(new Class<?>[0]));

	        for (Module m : x) {
	            m.setHidden(visible);
	        }
	    }
	}
}
