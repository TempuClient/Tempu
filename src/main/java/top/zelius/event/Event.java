package top.zelius.event;

import top.zelius.Tempu;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Event {
	private boolean cancelled;
	
	public Event call() {
	    Tempu.instance.getEventBus().post(this);
	    return this;
	}
}