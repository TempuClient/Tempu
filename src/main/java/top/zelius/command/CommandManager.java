package top.zelius.command;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import top.zelius.Tempu;
import top.zelius.command.commands.*;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.netty.ChatSendEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.setting.Setting;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.DoubleSliderValue;
import top.zelius.module.setting.impl.ModeValue;
import top.zelius.module.setting.impl.SliderValue;
import net.minecraft.util.EnumChatFormatting;

public class CommandManager {
  private final List<Command> commands = new ArrayList<>();
  private String prefix = ".";

  public CommandManager() {
    Tempu.instance.getEventBus().register(this);
    add(
        new ConfigCommand(),
        new HelpCommand(),
        new BindCommand(),
        new ToggleCommand(),
        new FriendCommand(),
        new TransactionCommand(),
        new ClearCommand(),
        new GameCommand(),
        new PingCommand(),
        new LinkCommand());
  }

  @EventLink
  public void onChatSend(ChatSendEvent e) {
    String message = e.getMessage();
    if (message == null || !message.startsWith(prefix)) {
      return;
    }

    e.setCancelled(true);
    String[] arguments = message.substring(prefix.length()).trim().split("\\s+");
    String name = arguments[0];

    Command command = find(name);
    if (command != null) {
      command.onExecute(Arrays.copyOfRange(arguments, 1, arguments.length));
      return;
    }

    Module module = Tempu.instance.getModuleManager().getModule(name);
    if (module != null) {
      configureModule(module, arguments);
      return;
    }

    CommandOutput.error("Unknown command " + EnumChatFormatting.WHITE + prefix + name + EnumChatFormatting.RED
        + ". Use " + EnumChatFormatting.WHITE + prefix + "help" + EnumChatFormatting.RED + ".");
  }

  /** Handles {@code .<module> <setting> <value...>}. */
  private void configureModule(Module module, String[] arguments) {
    if (arguments.length < 2) {
      CommandOutput.info("Usage: " + prefix + module.getModuleInfo().name().toLowerCase()
          + " <setting> <value>");
      return;
    }

    Setting setting = module.getSettingAlternative(arguments[1]);
    if (setting == null) {
      CommandOutput.error("Setting " + EnumChatFormatting.WHITE + arguments[1] + EnumChatFormatting.RED
          + " doesn't exist in " + EnumChatFormatting.WHITE + module.getModuleInfo().name()
          + EnumChatFormatting.RED + ".");
      return;
    }

    try {
      applyValue(setting, arguments);
      CommandOutput.success(EnumChatFormatting.WHITE + module.getModuleInfo().name() + EnumChatFormatting.GREEN
          + " " + setting.getName() + " updated.");
    } catch (NumberFormatException | ArrayIndexOutOfBoundsException ex) {
      CommandOutput.error("Invalid value for " + EnumChatFormatting.WHITE + setting.getName()
          + EnumChatFormatting.RED + ".");
    }
  }

  private void applyValue(Setting setting, String[] arguments) {
    if (setting instanceof BooleanValue) {
      ((BooleanValue) setting).setEnabled(Boolean.parseBoolean(arguments[2]));
    } else if (setting instanceof SliderValue) {
      ((SliderValue) setting).setValue(Double.parseDouble(arguments[2]));
    } else if (setting instanceof DoubleSliderValue) {
      ((DoubleSliderValue) setting).setValueMin(Double.parseDouble(arguments[2]));
      ((DoubleSliderValue) setting).setValueMax(Double.parseDouble(arguments[3]));
    } else if (setting instanceof ModeValue) {
      ((ModeValue) setting).setMode(arguments[2]);
    }
  }

  /** Finds a command by name or alias (case-insensitive), or {@code null}. */
  public Command find(String nameOrAlias) {
    for (Command command : commands) {
      if (command.name.equalsIgnoreCase(nameOrAlias) || command.alias.equalsIgnoreCase(nameOrAlias)) {
        return command;
      }
    }
    return null;
  }

  public Command getCommand(Class<? extends Command> clazz) {
    return commands.stream().filter(command -> command.getClass().equals(clazz)).findFirst().orElse(null);
  }

  private void add(Command... c) {
    commands.addAll(Arrays.asList(c));
  }

  public List<Command> getCommand() {
    return commands;
  }

  public void setPrefix(String prefix) {
    this.prefix = prefix;
  }

  public String getPrefix() {
    return prefix;
  }
}
