package top.zelius.event.impl.netty;

import top.zelius.event.Event;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class ChatSendEvent extends Event {
	private String message;
}
