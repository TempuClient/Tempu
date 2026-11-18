package top.zelius.utils.player;

import static top.zelius.utils.MinecraftHolder.mc;
import java.util.ArrayList;

import lombok.experimental.UtilityClass;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

@UtilityClass
public class FriendUtil {

	public ArrayList<Entity> friends = new ArrayList<>();

	public void addFriend(Entity en) {
		if (!isAFriend(en)) {
			friends.add(en);
		}
	}

	public boolean removeFriend(Entity en) {
		return friends.removeIf(friend -> isSameEntity(friend, en));
	}

	public ArrayList<Entity> getFriends() {
		return friends;
	}

	public boolean addFriend(String name) {
		boolean found = false;
		for (Entity entity : mc.theWorld.getLoadedEntityList()) {
			if (entity.getName().equalsIgnoreCase(name) || entity.getCustomNameTag().equalsIgnoreCase(name)) {
				if (!isAFriend(entity)) {
					addFriend(entity);
					found = true;
				}
			}
		}
		return found;
	}

	public boolean removeFriend(String name) {
		boolean removed = false;
		boolean found = false;
		for (NetworkPlayerInfo networkPlayerInfo : new ArrayList<>(mc.getNetHandler().getPlayerInfoMap())) {
			if (networkPlayerInfo.getDisplayName() != null) {
				String playerName = networkPlayerInfo.getDisplayName().getUnformattedText();
				Entity entity = mc.theWorld.getPlayerEntityByName(playerName);
				if (entity != null && (entity.getName().equalsIgnoreCase(name)
						|| entity.getCustomNameTag().equalsIgnoreCase(name))) {
					removed = removeFriend(entity);
					found = true;
				}
			}
		}
		return found && removed;
	}

	public boolean isAFriend(Entity entity) {
		if (entity == mc.thePlayer)
			return true;
		return friends.stream().anyMatch(friend -> isSameEntity(friend, entity));
	}

	/**
	 * Friends are matched by name for players: the entity object is replaced when the
	 * player respawns or changes world, so comparing instances would lose the friend.
	 */
	private boolean isSameEntity(Entity friend, Entity other) {
		if (friend.equals(other)) {
			return true;
		}
		return friend instanceof EntityPlayer && other instanceof EntityPlayer
				&& friend.getName().equalsIgnoreCase(other.getName());
	}
}
