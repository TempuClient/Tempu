package top.zelius.command.commands;

import java.util.List;

import top.zelius.command.Command;
import top.zelius.utils.player.FriendUtil;
import net.minecraft.entity.Entity;
import net.minecraft.util.EnumChatFormatting;

public class FriendCommand extends Command {

	public FriendCommand() {
		super("Friend", "Save or remove friends", "fr", ".friend <add|remove|list> [name]");
	}

	@Override
	public void onExecute(String[] args) {
		if (args.length == 0 || (args.length == 1 && args[0].equalsIgnoreCase("list"))) {
			listFriends();
		} else if (args.length == 2 && args[0].equalsIgnoreCase("add")) {
			withPlayer(args[1], this::addFriend);
		} else if (args.length == 2 && args[0].equalsIgnoreCase("remove")) {
			withPlayer(args[1], this::removeFriend);
		} else {
			usage();
		}
	}

	private void withPlayer(String name, java.util.function.Consumer<Entity> action) {
		Entity entity = findEntity(name);
		if (entity == null) {
			error("Player " + highlight(name) + EnumChatFormatting.RED + " not found.");
			return;
		}
		action.accept(entity);
	}

	private void listFriends() {
		List<Entity> friends = FriendUtil.getFriends();
		if (friends.isEmpty()) {
			info("You have no friends yet.");
			return;
		}
		info("Friends (" + friends.size() + "):");
		friends.forEach(friend -> info(" - " + highlight(friend.getName())));
	}

	private void addFriend(Entity entity) {
		if (FriendUtil.isAFriend(entity)) {
			warn(highlight(entity.getName()) + EnumChatFormatting.YELLOW + " is already your friend.");
			return;
		}
		FriendUtil.addFriend(entity);
		success("Added " + highlight(entity.getName()) + EnumChatFormatting.GREEN + " to your friends.");
	}

	private void removeFriend(Entity entity) {
		if (FriendUtil.removeFriend(entity)) {
			success("Removed " + highlight(entity.getName()) + EnumChatFormatting.GREEN + " from your friends.");
		} else {
			warn(highlight(entity.getName()) + EnumChatFormatting.YELLOW + " is not in your friends list.");
		}
	}

	private String highlight(String text) {
		return EnumChatFormatting.WHITE + text;
	}

	private Entity findEntity(String name) {
		return mc.theWorld.getLoadedEntityList().stream()
				.filter(entity -> entity.getName().equalsIgnoreCase(name)).findFirst().orElse(null);
	}
}
