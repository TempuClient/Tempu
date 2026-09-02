package top.zelius.module.impl.other;

import java.io.File;
import java.util.Arrays;

import top.zelius.Tempu;
import top.zelius.command.CommandManager;
import top.zelius.module.ModuleManager;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.impl.visuals.ClickGui;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.utils.Loona;

@ModuleInfo(name = "SelfDestruct", category = Category.Other)
public class SelfDestruct extends Module {

	private final File logsDirectory = new File(Loona.mc.mcDataDir + File.separator + "logs" + File.separator);

	private BooleanValue deleteLogs = new BooleanValue("Delete logs", true);
	private BooleanValue removePrefix = new BooleanValue("Remove Prefix", true);
	private BooleanValue removeClickgui = new BooleanValue("Remove ClickGui", true);
	private BooleanValue removeBind = new BooleanValue("Remove Binds", false);
	private BooleanValue hiddenModules = new BooleanValue("Hidden Modules", true);
	
	public SelfDestruct() {
		this.registerSetting(deleteLogs, removePrefix, removeClickgui, removeBind, hiddenModules);
	}
	
	@Override
	public void onEnable() {
	    if (deleteLogs.isToggled()) {
	        deleteLogs();
	    }
	    
	    CommandManager commandManager = Tempu.instance.getCommandManager();
	    ModuleManager moduleManager = Tempu.instance.getModuleManager();
	    ClickGui clickGuiModule = (ClickGui) moduleManager.getModule(ClickGui.class);
	    
	    if (removePrefix.isToggled()) {
	        commandManager.setPrefix(" ");
	    }
	    
	    if (removeClickgui.isToggled() && clickGuiModule != null) {
	        clickGuiModule.setKey(0);
	    }
	    
	    if (removeBind.isToggled()) {
	        moduleManager.getModule().forEach(m -> m.setKey(0));
	    }
	    
	    if (hiddenModules.isToggled()) {
	        moduleManager.getModule().forEach(m -> m.setToggled(false));
	    }
	    
	    if (mc != null) {
	        mc.displayGuiScreen(null);
	    }
	}

    private void deleteLogs() {
        if (logsDirectory.exists()) {
            File[] files = logsDirectory.listFiles();
            if (files != null) {
                Arrays.stream(files).filter(file -> file.getName().endsWith("log.gz")).forEach(File::delete);
            }
        }
    }
}
