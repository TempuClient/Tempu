package top.zelius.command.commands;

import top.zelius.command.Command;
import top.zelius.utils.player.CombatUtil;

public class PingCommand extends Command {

	public PingCommand() {
		super("Ping", "Show your latency", "pong", ".ping");
	}

	@Override
	public void onExecute(String[] args) {
	    if (args.length == 0) {
	        int ping = CombatUtil.getPing(mc.thePlayer);
	        String color;
	        if (ping >= 0 && ping <= 99) {
	            color = getColor("Green");
	        } else if (ping >= 100 && ping <= 199) {
	            color = getColor("Yellow");
	        } else {
	            color = getColor("Red");
	        }
	        this.sendChat(getColor("White") + " Your ping: " + color + ping + "ms");
	    }
	}
}
