package top.zelius.command.commands;

import java.util.List;

import net.minecraft.client.Minecraft;
import top.zelius.command.Command;
import top.zelius.ui.auth.AccountManager;
import top.zelius.ui.auth.MicrosoftAccount;
import top.zelius.ui.auth.MicrosoftLogin;

/**
 * .link            -> abre el login de Microsoft, guarda la cuenta e inicia sesión con ella.
 * .link list       -> lista las cuentas guardadas.
 * .link use <name> -> inicia sesión con una cuenta guardada.
 * .link remove <n> -> borra una cuenta guardada.
 */
public class LinkCommand extends Command {

	public LinkCommand() {
		super("Link", "Link/save Microsoft accounts", "alt", ".link [list|use <name>|remove <name>]");
	}

	@Override
	public void onExecute(String[] args) {
		String sub = args.length > 0 ? args[0].toLowerCase() : "";

		switch (sub) {
		case "":
			link();
			break;
		case "list":
			list();
			break;
		case "use":
			if (args.length < 2) {
				say(getColor("Red") + "Usage: .link use <name>");
				return;
			}
			use(args[1]);
			break;
		case "remove":
			if (args.length < 2) {
				say(getColor("Red") + "Usage: .link remove <name>");
				return;
			}
			if (AccountManager.INSTANCE.remove(args[1])) {
				say(getColor("Green") + "Removed " + args[1]);
			} else {
				say(getColor("Red") + "No saved account named " + args[1]);
			}
			break;
		default:
			say(getColor("Red") + "Usage: .link [list|use <name>|remove <name>]");
		}
	}

	private void link() {
		say(getColor("Yellow") + "Opening Microsoft login... (link copied to clipboard, paste it in your browser if it does not open)");
		new Thread(() -> {
			try {
				MicrosoftAccount account = new MicrosoftAccount("", "", "", "");
				MicrosoftLogin.getRefreshToken(refreshToken -> {
					if (refreshToken == null || refreshToken.isEmpty()) {
						say(getColor("Red") + "Microsoft login failed.");
						return;
					}
					account.setRefreshToken(refreshToken);
					if (account.login()) {
						AccountManager.INSTANCE.addMicrosoft(account);
						say(getColor("Green") + "Linked and saved " + account.getName());
					} else {
						say(getColor("Red") + (MicrosoftLogin.lastError.isEmpty() ? "Could not log in." : MicrosoftLogin.lastError));
					}
				});
			} catch (Exception e) {
				e.printStackTrace();
				say(getColor("Red") + "Could not start Microsoft login.");
			}
		}, "Tempu-Link").start();
	}

	private void list() {
		List<AccountManager.Saved> accounts = AccountManager.INSTANCE.getAccounts();
		if (accounts.isEmpty()) {
			say(getColor("Gray") + "No saved accounts. Use .link to add one.");
			return;
		}
		for (AccountManager.Saved s : accounts) {
			say(getColor("Green") + " - " + getColor("White") + s.name + getColor("Gray") + " ["
					+ (s.isMicrosoft() ? "Microsoft" : "Cracked") + "]");
		}
	}

	private void use(String name) {
		AccountManager.Saved saved = AccountManager.INSTANCE.find(name);
		if (saved == null) {
			say(getColor("Red") + "No saved account named " + name);
			return;
		}
		new Thread(() -> {
			if (AccountManager.INSTANCE.login(saved)) {
				say(getColor("Green") + "Logged in as " + saved.name);
			} else {
				say(getColor("Red") + (AccountManager.INSTANCE.lastError.isEmpty() ? "Login failed." : AccountManager.INSTANCE.lastError));
			}
		}, "Tempu-Link").start();
	}

	/** El chat solo se toca desde el hilo principal del juego. */
	private void say(String text) {
		Minecraft m = Minecraft.getMinecraft();
		m.addScheduledTask(() -> sendChat("%s", text));
	}
}
