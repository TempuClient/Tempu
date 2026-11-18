package top.zelius.utils.misc;

import java.util.List;

import top.zelius.Tempu;
import top.zelius.module.ModuleManager;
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

/** Controls which "render only" modules appear in the HUD module list. */
public final class HiddenUtil {

	private static final Class<?>[] NON_COMBAT_MODULES = {
			Tweaks.class,
			Ambience.class,
			ClickGui.class,
			Fullbright.class,
			HUD.class,
			Nametags.class,
			CpsDisplay.class,
			ESP.class,
			FreeLook.class,
			Trajectories.class,
			Sprint.class,
			AutoLeave.class,
			Autoplay.class,
			Inventory.class,
			MidClick.class
	};

	private HiddenUtil() {
	}

	/** Shows or hides the render-only modules in the module list. */
	public static void setVisible(boolean visible) {
		ModuleManager moduleManager = Tempu.instance.getModuleManager();
		if (moduleManager == null) {
			return;
		}

		List<Module> modules = moduleManager.getModule(NON_COMBAT_MODULES);
		modules.forEach(module -> module.setListed(visible));
	}
}
