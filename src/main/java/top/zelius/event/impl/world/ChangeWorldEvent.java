package top.zelius.event.impl.world;

import top.zelius.event.Event;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.multiplayer.WorldClient;

@RequiredArgsConstructor
@Getter
public class ChangeWorldEvent extends Event {
    private final WorldClient worldClient;
}