package top.zelius.command.commands;

import java.util.List;

import top.zelius.command.Command;
import top.zelius.ui.auth.AccountManager;
import top.zelius.ui.auth.MicrosoftAccount;
import top.zelius.ui.auth.MicrosoftLogin;
import net.minecraft.util.EnumChatFormatting;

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
				usage();
				return;
			}
			use(args[1]);
			break;
		case "remove":
			if (args.length < 2) {
				usage();
				return;
			}
			if (AccountManager.INSTANCE.remove(args[1])) {
				success("Removed account " + args[1] + ".");
			} else {
				error("No saved account named " + args[1] + ".");
			}
			break;
		default:
			usage();
		}
	}

	private void link() {
		warn("Opening Microsoft login... (link copied to clipboard, paste it in your browser if it does not open)");
		new Thread(() -> {
			try {
				MicrosoftAccount account = new MicrosoftAccount("", "", "", "");
				MicrosoftLogin.getRefreshToken(refreshToken -> {
					if (refreshToken == null || refreshToken.isEmpty()) {
						later(() -> error("Microsoft login failed."));
						return;
					}
					account.setRefreshToken(refreshToken);
					if (account.login()) {
						AccountManager.INSTANCE.addMicrosoft(account);
						later(() -> success("Linked and saved " + account.getName() + "."));
					} else {
						later(() -> error(MicrosoftLogin.lastError.isEmpty() ? "Could not log in." : MicrosoftLogin.lastError));
					}
				});
			} catch (Exception e) {
				e.printStackTrace();
				later(() -> error("Could not start Microsoft login."));
			}
		}, "Tempu-Link").start();
	}

	private void list() {
		List<AccountManager.Saved> accounts = AccountManager.INSTANCE.getAccounts();
		if (accounts.isEmpty()) {
			info("No saved accounts. Use .link to add one.");
			return;
		}
		for (AccountManager.Saved s : accounts) {
			info(" - " + EnumChatFormatting.WHITE + s.name + EnumChatFormatting.DARK_GRAY + " ["
					+ EnumChatFormatting.GRAY + (s.isMicrosoft() ? "Microsoft" : "Cracked") + EnumChatFormatting.DARK_GRAY + "]");
		}
	}

	private void use(String name) {
		AccountManager.Saved saved = AccountManager.INSTANCE.find(name);
		if (saved == null) {
			error("No saved account named " + name + ".");
			return;
		}
		new Thread(() -> {
			if (AccountManager.INSTANCE.login(saved)) {
				later(() -> success("Logged in as " + saved.name + "."));
			} else {
				later(() -> error(AccountManager.INSTANCE.lastError.isEmpty() ? "Login failed." : AccountManager.INSTANCE.lastError));
			}
		}, "Tempu-Link").start();
	}

	/** El chat solo se toca desde el hilo principal del juego. */
	private void later(Runnable action) {
		mc.addScheduledTask(action);
	}
}
