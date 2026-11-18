package top.zelius.command;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.Minecraft;

@Getter
@RequiredArgsConstructor
public abstract class Command {

    protected static final Minecraft mc = Minecraft.getMinecraft();

    public final String name;
    public final String desc;
    public final String alias;
    public final String syntax;

    public abstract void onExecute(String[] args);

    protected void info(String message) {
        CommandOutput.info(message);
    }

    protected void success(String message) {
        CommandOutput.success(message);
    }

    protected void warn(String message) {
        CommandOutput.warn(message);
    }

    protected void error(String message) {
        CommandOutput.error(message);
    }

    protected void usage() {
        CommandOutput.error("Usage: " + syntax);
    }

    protected void clearChat() {
        mc.ingameGUI.getChatGUI().clearChatMessages();
    }
}
