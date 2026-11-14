package top.zelius.ui.auth;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Session;
import top.zelius.mixin.interfaces.IMinecraft;

/**
 * Cuentas guardadas del Alt Manager. Se persisten en {@code <mcDataDir>/Tempu/accounts.json}.
 * Las cuentas Microsoft guardan solo el refresh token (el access token se renueva al entrar).
 */
public final class AccountManager {

	public static final AccountManager INSTANCE = new AccountManager();

	/** Entrada guardada. type = "microsoft" o "cracked". */
	public static final class Saved {
		public String type;
		public String name;
		public String uuid;
		public String refreshToken;

		public Saved(String type, String name, String uuid, String refreshToken) {
			this.type = type;
			this.name = name;
			this.uuid = uuid;
			this.refreshToken = refreshToken;
		}

		public boolean isMicrosoft() {
			return "microsoft".equals(type);
		}
	}

	private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
	private final List<Saved> accounts = new ArrayList<>();
	private boolean loaded;

	private AccountManager() {
	}

	private File file() {
		File dir = new File(Minecraft.getMinecraft().mcDataDir, "Tempu");
		if (!dir.isDirectory()) {
			dir.mkdirs();
		}
		return new File(dir, "accounts.json");
	}

	private synchronized void ensureLoaded() {
		if (loaded) {
			return;
		}
		loaded = true;
		File f = file();
		if (!f.isFile()) {
			return;
		}
		try (FileReader reader = new FileReader(f)) {
			JsonElement root = new JsonParser().parse(reader);
			if (root == null || !root.isJsonArray()) {
				return;
			}
			JsonArray arr = root.getAsJsonArray();
			for (JsonElement el : arr) {
				if (!el.isJsonObject()) {
					continue;
				}
				JsonObject o = el.getAsJsonObject();
				accounts.add(new Saved(str(o, "type"), str(o, "name"), str(o, "uuid"), str(o, "refreshToken")));
			}
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private static String str(JsonObject o, String key) {
		return o.has(key) && !o.get(key).isJsonNull() ? o.get(key).getAsString() : "";
	}

	public synchronized void save() {
		try (FileWriter writer = new FileWriter(file())) {
			gson.toJson(accounts, writer);
		} catch (IOException e) {
			e.printStackTrace();
		}
	}

	public synchronized List<Saved> getAccounts() {
		ensureLoaded();
		return new ArrayList<>(accounts);
	}

	public synchronized Saved find(String name) {
		ensureLoaded();
		for (Saved s : accounts) {
			if (s.name.equalsIgnoreCase(name)) {
				return s;
			}
		}
		return null;
	}

	/** Añade o actualiza (por nombre) una cuenta y guarda a disco. */
	public synchronized void add(Saved account) {
		ensureLoaded();
		Saved existing = find(account.name);
		if (existing != null) {
			existing.type = account.type;
			existing.uuid = account.uuid;
			existing.refreshToken = account.refreshToken;
		} else {
			accounts.add(account);
		}
		save();
	}

	/** Guarda una cuenta Microsoft ya iniciada (usa su refresh token actual). */
	public void addMicrosoft(MicrosoftAccount acc) {
		if (acc.getName() == null || acc.getName().isEmpty() || acc.getRefreshToken() == null
				|| acc.getRefreshToken().isEmpty()) {
			return;
		}
		add(new Saved("microsoft", acc.getName(), acc.getUuid(), acc.getRefreshToken()));
	}

	public void addCracked(String name) {
		add(new Saved("cracked", name, "none", ""));
	}

	public synchronized boolean remove(String name) {
		ensureLoaded();
		Saved s = find(name);
		if (s == null) {
			return false;
		}
		accounts.remove(s);
		save();
		return true;
	}

	/** Motivo del último fallo de {@link #login(Saved)}. */
	public volatile String lastError = "";

	/**
	 * Inicia sesión con una cuenta guardada. Bloquea (red) para cuentas Microsoft: llamar fuera del hilo
	 * principal. Es synchronized para que dos intentos seguidos (doble clic, Use + .link use) no gasten el mismo
	 * refresh token a la vez: Microsoft lo rota en cada uso y el segundo intento fallaria con la cuenta ya activa.
	 */
	public synchronized boolean login(Saved saved) {
		lastError = "";
		if (saved == null) {
			lastError = "No account selected";
			return false;
		}
		if (!saved.isMicrosoft()) {
			((IMinecraft) Minecraft.getMinecraft()).setSession(new Session(saved.name, "none", "none", "mojang"));
			return true;
		}
		MicrosoftAccount acc = new MicrosoftAccount(saved.name, saved.uuid, "", saved.refreshToken);
		if (!acc.login()) {
			lastError = MicrosoftLogin.lastError.isEmpty() ? "Login failed" : MicrosoftLogin.lastError;
			return false;
		}
		// el refresh token rota: se guarda el nuevo (y el nombre por si lo cambiaron en Minecraft)
		saved.uuid = acc.getUuid();
		saved.refreshToken = acc.getRefreshToken();
		if (!saved.name.equalsIgnoreCase(acc.getName())) {
			saved.name = acc.getName();
		}
		save();
		return true;
	}
}
