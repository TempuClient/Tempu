package top.zelius.command;

import static top.zelius.utils.MinecraftHolder.mc;

import top.zelius.utils.player.PlayerUtil;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;

/** Sends chat feedback to the player, every message carrying the client prefix. */
public final class CommandOutput {

	public static final String PREFIX = EnumChatFormatting.DARK_GRAY + "[" + EnumChatFormatting.AQUA + "Tempu"
			+ EnumChatFormatting.DARK_GRAY + "] " + EnumChatFormatting.RESET;

	private CommandOutput() {
	}

	public static void info(String message) {
		send(EnumChatFormatting.GRAY, message);
	}

	public static void success(String message) {
		send(EnumChatFormatting.GREEN, message);
	}

	public static void warn(String message) {
		send(EnumChatFormatting.YELLOW, message);
	}

	public static void error(String message) {
		send(EnumChatFormatting.RED, message);
	}

	/** Sends a line exactly as given, without the prefix. */
	public static void raw(String line) {
		if (PlayerUtil.inGame()) {
			mc.thePlayer.addChatMessage(new ChatComponentText(line));
		}
	}

	private static void send(EnumChatFormatting color, String message) {
		raw(PREFIX + color + message);
	}
}
