package top.zelius.event.impl.move;

import top.zelius.event.Event;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class HitSlowDownEvent extends Event {
    private double slowDown;
    private boolean sprint;
}
