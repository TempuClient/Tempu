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
import top.zelius.utils.player.PlayerUtil;

public class CommandManager {
  private List<Command> commands = new ArrayList<>();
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
    try {
      String message = e.getMessage();

      if (message.startsWith(prefix)) {
        e.setCancelled(true);
        message = message.substring(1);

        String[] arguments = message.split(" ");
        String cmdName = arguments[0];
        for (Command cmd : commands) {
          if (cmd.name.equalsIgnoreCase(cmdName) || cmd.alias.equalsIgnoreCase(cmdName)) {
            String[] args = Arrays.copyOfRange(arguments, 1, arguments.length);
            cmd.onExecute(args);
            return;
          }
        }

        for (final Module module : Tempu.instance.getModuleManager().getModule()) {
          if (module.getModuleInfo().name().equalsIgnoreCase(cmdName)) {
            if (arguments.length > 1) {
              if (module.getSettingAlternative(arguments[1]) != null) {
                final Setting setting = module.getSettingAlternative(arguments[1]);

                try {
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
                } catch (final NumberFormatException ignored) {
                  return;
                } catch (final ArrayIndexOutOfBoundsException ignored) {
                  return;
                }
              } else {
                PlayerUtil.send("§c'" + arguments[1] + "' setting doesn't exist");
                return;
              }
            }
          }
        }
        // PlayerUtil.send("§c'" + cmdName + "' doesn't exist");
      }
    } catch (NullPointerException ignorethatshit) {
    }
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

  /**
   * @return the prefix
   */
  public String getPrefix() {
    return prefix;
  }
}
