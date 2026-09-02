package top.zelius.command.commands;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.module.impl.Module;
import net.minecraft.util.EnumChatFormatting;

public class ToggleCommand extends Command {

    public ToggleCommand() {
		super("Toggle", "Toggles modules", "t", ".toggle");
	}

	@Override
    public void onExecute(String[] args) {
        if (args.length != 1) {
        	this.sendChat(getColor("Gray") + " " + getAll());
        } else {
            String module = args[0];
            Module mod = Tempu.instance.getModuleManager().getModule(module);
            if (mod == null) {
            	this.sendChat(getColor("Red") + " Module not found!");
            } else {
            	Tempu.instance.getModuleManager().getModule(module).toggle();
                this.sendChat(getColor("White") + " %s " + getColor("Gray") + "%s", Tempu.instance.getModuleManager().getModule(module).getModuleInfo().name(), Tempu.instance.getModuleManager().getModule(module).isEnabled() ? EnumChatFormatting.GREEN + "enabled": getColor("Red") + "disabled.");
                Tempu.instance.getConfigManager().save();
            }
        }
    }

    public String getAll() {
        return syntax + " - " + desc;
    }
}