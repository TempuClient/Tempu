package top.zelius.utils.network;

import top.zelius.utils.client.Cold;
import lombok.Getter;
import net.minecraft.network.Packet;

/** A packet together with a timer started when it was queued. */
@Getter
public class TimedPacket {

    private final Packet<?> packet;
    private final Cold cold = new Cold();

    public TimedPacket(Packet<?> packet) {
        this.packet = packet;
    }
}
