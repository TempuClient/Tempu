package top.zelius.command.commands;

import java.util.concurrent.atomic.AtomicBoolean;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.netty.PacketEvent;
import net.minecraft.network.play.server.S32PacketConfirmTransaction;

public class TransactionCommand extends Command {
	
	public TransactionCommand() {
		super("Transaction", "Show server transaction IDs", "s32", ".transaction");
        Tempu.instance.getEventBus().register(this);
	}

    private AtomicBoolean toggle = new AtomicBoolean(false);

    @Override
    public void onExecute(String[] args) {
        toggle.set(!toggle.get());
    }

    @EventLink
    public void onPacket(PacketEvent e) {
        if (!toggle.get()) return;
        if (e.getPacket() instanceof S32PacketConfirmTransaction) {
            this.sendChat(getColor("Red") + " [Transaction ID]: " + getColor("White") + ((S32PacketConfirmTransaction) e.getPacket()).getActionNumber());
        }
    }
}