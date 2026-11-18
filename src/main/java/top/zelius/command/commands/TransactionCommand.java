package top.zelius.command.commands;

import java.util.concurrent.atomic.AtomicBoolean;

import top.zelius.Tempu;
import top.zelius.command.Command;
import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.netty.PacketEvent;
import net.minecraft.network.play.server.S32PacketConfirmTransaction;
import net.minecraft.util.EnumChatFormatting;

public class TransactionCommand extends Command {
	
	public TransactionCommand() {
		super("Transaction", "Toggle logging of server transaction IDs", "s32", ".transaction");
        Tempu.instance.getEventBus().register(this);
	}

    private AtomicBoolean toggle = new AtomicBoolean(false);

    @Override
    public void onExecute(String[] args) {
        boolean enabled = !toggle.get();
        toggle.set(enabled);
        info("Transaction logging " + (enabled ? EnumChatFormatting.GREEN + "enabled" : EnumChatFormatting.RED + "disabled")
                + EnumChatFormatting.GRAY + ".");
    }

    @EventLink
    public void onPacket(PacketEvent e) {
        if (!toggle.get()) return;
        if (e.getPacket() instanceof S32PacketConfirmTransaction) {
            info("Transaction ID: " + EnumChatFormatting.WHITE + ((S32PacketConfirmTransaction) e.getPacket()).getActionNumber());
        }
    }
}