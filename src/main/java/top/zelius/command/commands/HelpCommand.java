package top.zelius.command.commands;

import top.zelius.Tempu;
import top.zelius.command.Command;

public class HelpCommand extends Command {

	public HelpCommand() {
		super("Help", "ayuda", "Show the all commands", ".help");
	}

	@Override
	public void onExecute(String[] args) {
	    if(args.length != 1) {
	        StringBuilder message = new StringBuilder();
	        
	        for(Command c : Tempu.instance.getCommandManager().getCommand()) {
	            message.append(getColor("Green")).append(" - ").append(getColor("White")).append(getColor("Blue")).append(c.syntax).append(getColor("Gray") +" [").append(c.desc + "]").append("\n");
	        }

	        this.sendChat(message.toString());
	    }
	}
}