package top.zelius.command.commands;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.module.impl.Module;
import top.zelius.utils.misc.KeybindUtil;

public class BindCommand extends Command {

	public BindCommand() {
		super("Bind", "Sets binds for modules", "b", ".bind <module> <key>");
	}

	@Override
	public void onExecute(String[] args) {
		if (args.length != 2) {
			this.sendChat(getColor("Red") + "Syntax Error.");
			return;
		}

		String key = args[0];
		String value = args[1];

		if (key.equals(Tempu.instance.getCommandManager().getPrefix())) {
			key = "none";
		}

		Module mod = Tempu.instance.getModuleManager().getModule(key);

		if (mod != null) {
			KeybindUtil.instance.bind(mod, KeybindUtil.instance.toInt(value));
			this.sendChat(String.format("Bound %s to %s!", mod.getModuleInfo().name(), value));
			Tempu.instance.getConfigManager().save();
		} else {
			this.sendChat(getColor("Red") + "Key or module §cwas not found!", value);
		}
	}
}