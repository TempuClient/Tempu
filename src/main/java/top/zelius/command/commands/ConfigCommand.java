package top.zelius.command.commands;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.config.Config;
import top.zelius.config.ConfigManager;
import net.minecraft.util.EnumChatFormatting;

public class ConfigCommand extends Command {

	public ConfigCommand() {
		super("Config", "Save, load or remove configs", "cfg", ".cfg <load|save|remove|list|folder> [name]");
	}

	@Override
	public void onExecute(String[] args) {
		Tempu.instance.saveAll();
		ConfigManager configs = Tempu.instance.getConfigManager();

		if (args.length == 1 && args[0].equalsIgnoreCase("list")) {
			listConfigs(configs);
		} else if (args.length == 1 && (args[0].equalsIgnoreCase("folder") || args[0].equalsIgnoreCase("open"))) {
			openFolder(configs);
		} else if (args.length == 2 && args[0].equalsIgnoreCase("load")) {
			load(configs, args[1]);
		} else if (args.length == 2 && args[0].equalsIgnoreCase("save")) {
			save(configs, args[1]);
		} else if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
			remove(configs, args[1]);
		} else {
			usage();
		}
	}

	private void load(ConfigManager configs, String name) {
		Config config = find(configs, name);
		if (config == null) {
			error("No config named " + highlight(name) + EnumChatFormatting.RED + ".");
			return;
		}
		configs.setConfig(config);
		success("Loaded config " + highlight(config.getName()) + EnumChatFormatting.GREEN + ".");
	}

	private void save(ConfigManager configs, String name) {
		configs.copyConfig(configs.getConfig(), name + ".json");
		configs.discoverConfigs();
		success("Saved config as " + highlight(name) + EnumChatFormatting.GREEN + ".");
	}

	private void remove(ConfigManager configs, String name) {
		Config config = find(configs, name);
		if (config == null) {
			error("No config named " + highlight(name) + EnumChatFormatting.RED + ".");
			return;
		}
		configs.deleteConfig(config);
		success("Removed config " + highlight(config.getName()) + EnumChatFormatting.GREEN + ".");
	}

	private void listConfigs(ConfigManager configs) {
		info("Available configs (" + configs.getConfigs().size() + "):");
		for (Config config : configs.getConfigs()) {
			info(" - " + highlight(config.getName()));
		}
	}

	private void openFolder(ConfigManager configs) {
		try {
			Desktop.getDesktop().open(new File(String.valueOf(configs.configDirectory)));
		} catch (IllegalArgumentException | IOException | UnsupportedOperationException e) {
			error("Could not open the config folder.");
		}
	}

	private Config find(ConfigManager configs, String name) {
		for (Config config : configs.getConfigs()) {
			if (config.getName().equalsIgnoreCase(name)) {
				return config;
			}
		}
		return null;
	}

	private String highlight(String text) {
		return EnumChatFormatting.WHITE + text;
	}
}
