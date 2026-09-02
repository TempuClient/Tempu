package top.zelius.event.impl.player;

import top.zelius.event.Event;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class StrafeEvent extends Event {
    private float strafe, forward, friction, yaw;
}
