package top.zelius.command.commands;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.command.CommandManager;
import top.zelius.command.CommandOutput;
import net.minecraft.util.EnumChatFormatting;

public class HelpCommand extends Command {

	private static final String DIVIDER = EnumChatFormatting.DARK_GRAY + "" + EnumChatFormatting.STRIKETHROUGH
			+ "                                        ";

	public HelpCommand() {
		super("Help", "Show all commands, or details of one", "ayuda", ".help [command]");
	}

	@Override
	public void onExecute(String[] args) {
		CommandManager manager = Tempu.instance.getCommandManager();

		if (args.length == 0) {
			showAll(manager);
			return;
		}

		Command command = manager.find(args[0]);
		if (command == null) {
			error("Command '" + args[0] + "' not found. Use " + manager.getPrefix() + "help.");
			return;
		}
		showDetails(command);
	}

	private void showAll(CommandManager manager) {
		CommandOutput.raw(DIVIDER);
		CommandOutput.raw(CommandOutput.PREFIX + EnumChatFormatting.WHITE + "Commands " + EnumChatFormatting.DARK_GRAY
				+ "(" + EnumChatFormatting.GRAY + manager.getCommand().size() + EnumChatFormatting.DARK_GRAY + ")");
		for (Command command : manager.getCommand()) {
			CommandOutput.raw(EnumChatFormatting.AQUA + " " + command.syntax + EnumChatFormatting.DARK_GRAY + " - "
					+ EnumChatFormatting.GRAY + command.desc);
		}
		CommandOutput.raw("");
		CommandOutput.raw(EnumChatFormatting.GRAY + " Modules: " + EnumChatFormatting.WHITE + manager.getPrefix()
				+ "<module> <setting> <value>");
		CommandOutput.raw(EnumChatFormatting.GRAY + " Details: " + EnumChatFormatting.WHITE + manager.getPrefix()
				+ "help <command>");
		CommandOutput.raw(DIVIDER);
	}

	private void showDetails(Command command) {
		CommandOutput.raw(DIVIDER);
		CommandOutput.raw(CommandOutput.PREFIX + EnumChatFormatting.WHITE + command.name);
		CommandOutput.raw(detail("Description", command.desc));
		CommandOutput.raw(detail("Usage", command.syntax));
		CommandOutput.raw(detail("Alias", command.alias));
		CommandOutput.raw(DIVIDER);
	}

	private String detail(String label, String value) {
		return EnumChatFormatting.GRAY + " " + label + ": " + EnumChatFormatting.AQUA + value;
	}
}
