package top.zelius.event.impl.other;

import top.zelius.event.Event;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@AllArgsConstructor
@Getter
@Setter
public class MouseEvent extends Event {
	private int button;
}