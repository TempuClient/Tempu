package top.zelius.command.commands;

import top.zelius.command.Command;
import top.zelius.utils.player.CombatUtil;
import net.minecraft.util.EnumChatFormatting;

public class PingCommand extends Command {

	public PingCommand() {
		super("Ping", "Show your latency", "pong", ".ping");
	}

	@Override
	public void onExecute(String[] args) {
		int ping = CombatUtil.getPing(mc.thePlayer);
		info("Your ping: " + colorFor(ping) + ping + "ms");
	}

	private EnumChatFormatting colorFor(int ping) {
		if (ping < 100) {
			return EnumChatFormatting.GREEN;
		}
		return ping < 200 ? EnumChatFormatting.YELLOW : EnumChatFormatting.RED;
	}
}
