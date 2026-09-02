package top.zelius.mixin.mixins.packets;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import top.zelius.mixin.interfaces.packets.IC02PacketUseEntity;
import net.minecraft.network.play.client.C02PacketUseEntity;

@Mixin(C02PacketUseEntity.class)
public class MixinC02PacketUseEntity implements IC02PacketUseEntity {

	@Shadow
	private int entityId;

	@Override
	public int getEntityId() {
		return entityId;
	}
}
