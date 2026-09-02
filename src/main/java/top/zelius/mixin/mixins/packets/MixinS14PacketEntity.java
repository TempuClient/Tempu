package top.zelius.mixin.mixins.packets;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import top.zelius.mixin.interfaces.packets.IS14PacketEntity;
import net.minecraft.network.play.server.S14PacketEntity;

@Mixin(S14PacketEntity.class)
public class MixinS14PacketEntity implements IS14PacketEntity {

	@Shadow
    protected int entityId;

	@Override
	public int getEntityId() {
		return entityId;
	}
}
