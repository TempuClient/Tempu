package top.zelius.module.impl.other;

import java.util.concurrent.atomic.AtomicBoolean;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.move.PreMotionEvent;
import top.zelius.event.impl.netty.PacketEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.ModeValue;
import top.zelius.module.setting.impl.SliderValue;
import top.zelius.utils.client.Cold;
import net.minecraft.network.play.server.S02PacketChat;

@ModuleInfo(name = "AutoLeave", category = Category.Other)
public class AutoLeave extends Module {

	private ModeValue mode = new ModeValue("Mode", "/salir", "/salir");
    private final SliderValue delay = new SliderValue("Delay", 0, 0, 4000, 50);
    private final AtomicBoolean waiting = new AtomicBoolean(false);
    private final Cold timer = new Cold(0);

    public AutoLeave() {
        this.registerSetting(mode, delay);
    }

    @Override
    public void onEnable() {
        timer.reset();
    }

    @EventLink
    public void onTick(PreMotionEvent event) {
        if (waiting.get() && timer.getTime() >= delay.getInput()) {
            mc.thePlayer.sendChatMessage(mode.getMode());
            timer.reset();
            waiting.set(false);
        }
    }

    @EventLink
    public void onPacket(PacketEvent e) {
        if (e.getPacket() instanceof S02PacketChat) {
            S02PacketChat packet = (S02PacketChat) e.getPacket();
            String message = packet.getChatComponent().getUnformattedText();
            if (message.contains("Deseas salirte de la arena")) {
                waiting.set(true);
                timer.reset();
            }
        }
    }
}