package top.zelius.command.commands;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.module.impl.Module;
import net.minecraft.util.EnumChatFormatting;

public class ToggleCommand extends Command {

	public ToggleCommand() {
		super("Toggle", "Toggle a module on or off", "t", ".toggle <module>");
	}

	@Override
	public void onExecute(String[] args) {
		if (args.length != 1) {
			usage();
			return;
		}

		Module module = Tempu.instance.getModuleManager().getModule(args[0]);
		if (module == null) {
			error("Module " + EnumChatFormatting.WHITE + args[0] + EnumChatFormatting.RED + " not found.");
			return;
		}

		module.toggle();
		String state = module.isEnabled() ? EnumChatFormatting.GREEN + "enabled" : EnumChatFormatting.RED + "disabled";
		info(EnumChatFormatting.WHITE + module.getModuleInfo().name() + EnumChatFormatting.GRAY + " was " + state
				+ EnumChatFormatting.GRAY + ".");
		Tempu.instance.getConfigManager().save();
	}
}
