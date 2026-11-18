package top.zelius.command.commands;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.module.impl.Module;
import top.zelius.utils.misc.KeybindUtil;
import net.minecraft.util.EnumChatFormatting;

public class BindCommand extends Command {

	public BindCommand() {
		super("Bind", "Set the key of a module", "b", ".bind <module> <key>");
	}

	@Override
	public void onExecute(String[] args) {
		if (args.length != 2) {
			usage();
			return;
		}

		String moduleName = args[0];
		String key = args[1];

		if (moduleName.equals(Tempu.instance.getCommandManager().getPrefix())) {
			moduleName = "none";
		}

		Module module = Tempu.instance.getModuleManager().getModule(moduleName);
		if (module == null) {
			error("Module " + EnumChatFormatting.WHITE + moduleName + EnumChatFormatting.RED + " was not found.");
			return;
		}

		KeybindUtil.instance.bind(module, KeybindUtil.instance.toInt(key));
		success("Bound " + EnumChatFormatting.WHITE + module.getModuleInfo().name() + EnumChatFormatting.GREEN
				+ " to " + EnumChatFormatting.WHITE + key.toUpperCase() + EnumChatFormatting.GREEN + ".");
		Tempu.instance.getConfigManager().save();
	}
}
