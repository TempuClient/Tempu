package top.zelius.event.impl.other;

import top.zelius.event.Event;

public class GameEvent extends Event {
	public static class ShutdownEvent extends GameEvent { }
	public static class StartEvent extends GameEvent { }
}
