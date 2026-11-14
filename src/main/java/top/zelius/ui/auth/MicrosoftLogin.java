package top.zelius.ui.auth;

import java.awt.Desktop;
import java.io.OutputStream;
import java.io.UnsupportedEncodingException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.google.gson.Gson;
import com.google.gson.annotations.Expose;
import com.google.gson.annotations.SerializedName;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.SneakyThrows;
import lombok.experimental.UtilityClass;

@UtilityClass
public class MicrosoftLogin {

    @NoArgsConstructor
    @AllArgsConstructor
    public class LoginData {
        public String mcToken;
        public String newRefreshToken;
        public String uuid, username;

        public boolean isGood() {
            return mcToken != null;
        }
    }

    private final String CLIENT_ID = "ba89e6e0-8490-4a26-8746-f389a0d3ccc7", CLIENT_SECRET = "hlQ8Q~33jTRilP4yE-UtuOt9wG.ZFLqq6pErIa2B";
    private final int PORT = 8247;

    private Object httpServer;
    private Consumer<String> callback;

    /** Último link de login generado (para copiarlo / mostrarlo si el navegador no abre). */
    public volatile String lastUrl = "";

    /** Intenta abrir el navegador por varias vías. Devuelve true si alguna funcionó. */
    private boolean browse(final String url) {
        lastUrl = url;
        // 1) LWJGL (lo más fiable dentro de Minecraft 1.8.9)
        try {
            org.lwjgl.Sys.openURL(url);
            return true;
        } catch (Throwable ignored) {
        }
        // 2) java.awt.Desktop (puede fallar si el JVM va en modo headless)
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(new URI(url));
                return true;
            }
        } catch (Throwable ignored) {
        }
        // 3) comandos del sistema
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else {
                new ProcessBuilder("xdg-open", url).start();
            }
            return true;
        } catch (Throwable ignored) {
        }
        return false;
    }

    public void getRefreshToken(final Consumer<String> callback) {
        MicrosoftLogin.callback = callback;

        startServer();
        if (!browse("https://login.live.com/oauth20_authorize.srf?client_id=" + CLIENT_ID + "&client_secret=" + CLIENT_SECRET + "&response_type=code&redirect_uri=http://localhost:" + PORT + "&scope=XboxLive.signin%20offline_access&prompt=select_account")) {
            System.err.println("[Tempu] No se pudo abrir el navegador. Abre este link: " + lastUrl);
        }
        // Siempre copia el link al portapapeles como respaldo (hilo principal: AWT/LWJGL lo exigen)
        final String url = lastUrl;
        net.minecraft.client.Minecraft.getMinecraft().addScheduledTask(() ->
                net.minecraft.client.gui.GuiScreen.setClipboardString(url));
    }

    private final Gson gson = new Gson();

    /** Motivo del último fallo de {@link #login(String)} (vacío si fue bien). */
    public volatile String lastError = "";

    private LoginData fail(String reason) {
        lastError = reason;
        return new LoginData();
    }

    public LoginData login(String refreshToken) {
        lastError = "";
        try {
            // 1) Refresh del token de Microsoft
            final AuthTokenResponse res = gson.fromJson(
                    Browser.postExternal("https://login.live.com/oauth20_token.srf", "client_id=" + CLIENT_ID + "&client_secret=" + CLIENT_SECRET + "&refresh_token=" + refreshToken + "&grant_type=refresh_token&redirect_uri=http://localhost:" + PORT + "&prompt=select_account", false),
                    AuthTokenResponse.class
            );

            // Ojo: ante un error HTTP el cuerpo (JSON de error) también se parsea, asi que hay que mirar los campos
            if (res == null || res.access_token == null || res.access_token.isEmpty()) {
                return fail("Microsoft rejected the saved token - add the account again");
            }

            final String accessToken = res.access_token;
            // si Microsoft no devuelve uno nuevo, se conserva el anterior
            if (res.refresh_token != null && !res.refresh_token.isEmpty()) {
                refreshToken = res.refresh_token;
            }

            // 2) Xbox Live
            final XblXstsResponse xblRes = gson.fromJson(
                    Browser.postExternal("https://user.auth.xboxlive.com/user/authenticate",
                            "{\"Properties\":{\"AuthMethod\":\"RPS\",\"SiteName\":\"user.auth.xboxlive.com\",\"RpsTicket\":\"d=" + accessToken + "\"},\"RelyingParty\":\"http://auth.xboxlive.com\",\"TokenType\":\"JWT\"}", true),
                    XblXstsResponse.class);

            if (xblRes == null || xblRes.Token == null || xblRes.DisplayClaims == null
                    || xblRes.DisplayClaims.xui == null || xblRes.DisplayClaims.xui.length == 0) {
                return fail("Xbox Live authentication failed");
            }

            // 3) XSTS
            final XblXstsResponse xstsRes = gson.fromJson(
                    Browser.postExternal("https://xsts.auth.xboxlive.com/xsts/authorize",
                            "{\"Properties\":{\"SandboxId\":\"RETAIL\",\"UserTokens\":[\"" + xblRes.Token + "\"]},\"RelyingParty\":\"rp://api.minecraftservices.com/\",\"TokenType\":\"JWT\"}", true),
                    XblXstsResponse.class);

            if (xstsRes == null || xstsRes.Token == null) {
                return fail("XSTS failed (account has no Xbox profile or is restricted)");
            }

            // 4) Minecraft
            final McResponse mcRes = gson.fromJson(
                    Browser.postExternal("https://api.minecraftservices.com/authentication/login_with_xbox",
                            "{\"identityToken\":\"XBL3.0 x=" + xblRes.DisplayClaims.xui[0].uhs + ";" + xstsRes.Token + "\"}", true),
                    McResponse.class);

            if (mcRes == null || mcRes.access_token == null) {
                return fail("Minecraft services rejected the login (rate limited? wait a minute)");
            }

            // 5) Perfil
            final ProfileResponse profileRes = gson.fromJson(
                    Browser.getBearerResponse("https://api.minecraftservices.com/minecraft/profile", mcRes.access_token),
                    ProfileResponse.class);

            if (profileRes == null || profileRes.id == null || profileRes.name == null) {
                return fail("This Microsoft account does not own Minecraft Java");
            }

            return new LoginData(mcRes.access_token, refreshToken, profileRes.id, profileRes.name);
        } catch (Exception e) {
            e.printStackTrace();
            return fail("Network error: " + e.getClass().getSimpleName());
        }
    }

    public void startServer() {
        try {
            stopServer();
            Class<?> httpServerClass = Class.forName("com.sun.net.httpserver.HttpServer");
            Method createMethod = httpServerClass.getDeclaredMethod("create", InetSocketAddress.class, int.class);
            httpServer = createMethod.invoke(null, new InetSocketAddress(PORT), 0);

            Class<?> httpHandlerClass = Class.forName("com.sun.net.httpserver.HttpHandler");
            Method createContextMethod = httpServerClass.getMethod("createContext", String.class, httpHandlerClass);

            Object handler = Proxy.newProxyInstance(
                    httpHandlerClass.getClassLoader(),
                    new Class<?>[]{httpHandlerClass},
                    (proxy, method, args) -> {
                        if ("handle".equals(method.getName())) {
                            handleRequest(args[0]);
                        }
                        return null;
                    });

            createContextMethod.invoke(httpServer, "/", handler);

            Method startMethod = httpServerClass.getMethod("start");
            startMethod.invoke(httpServer);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @SneakyThrows
    public void stopServer() {

    	if (httpServer != null) {
    		Method stopMethod = httpServer.getClass().getMethod("stop", int.class);
    		stopMethod.invoke(httpServer, 0);
    		httpServer = null;
    	}
    }
    
    private void handleRequest(Object httpExchange) {
        try {
            Class<?> exchangeClass = httpExchange.getClass();

            Method getRequestMethod = exchangeClass.getDeclaredMethod("getRequestMethod");
            getRequestMethod.setAccessible(true);

            Method getRequestURI = exchangeClass.getDeclaredMethod("getRequestURI");
            getRequestURI.setAccessible(true);

            Method getResponseHeaders = exchangeClass.getDeclaredMethod("getResponseHeaders");
            getResponseHeaders.setAccessible(true);

            Method sendResponseHeaders = exchangeClass.getDeclaredMethod("sendResponseHeaders", int.class, long.class);
            sendResponseHeaders.setAccessible(true);

            Method getResponseBody = exchangeClass.getDeclaredMethod("getResponseBody");
            getResponseBody.setAccessible(true);

            String method = (String) getRequestMethod.invoke(httpExchange);

            if ("GET".equalsIgnoreCase(method)) {
                URI requestURI = (URI) getRequestURI.invoke(httpExchange);
            	String queryString = requestURI.getQuery();
            	List<NameValuePair> queryParameters = parse(queryString, StandardCharsets.UTF_8);

                boolean ok = false;
                for (NameValuePair pair : queryParameters) {
                    if ("code".equals(pair.getName())) {
                        handleCode(pair.getValue());
                        ok = true;
                        break;
                    }
                }

                if (!ok) {
                    writeText(httpExchange, "Cannot authenticate.");
                } else {
                    writeText(httpExchange, "<html>You may now close this page</html>");
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void writeText(Object httpExchange, String text) {
        try {
            Class<?> exchangeClass = httpExchange.getClass();

            Method getResponseHeaders = exchangeClass.getDeclaredMethod("getResponseHeaders");
            getResponseHeaders.setAccessible(true);

            Method sendResponseHeaders = exchangeClass.getDeclaredMethod("sendResponseHeaders", int.class, long.class);
            sendResponseHeaders.setAccessible(true);

            Method getResponseBody = exchangeClass.getDeclaredMethod("getResponseBody");
            getResponseBody.setAccessible(true);

            Object headers = getResponseHeaders.invoke(httpExchange);
            Method addHeader = headers.getClass().getMethod("add", String.class, String.class);
            addHeader.invoke(headers, "Content-Type", "text/html; charset=utf-8");

            sendResponseHeaders.invoke(httpExchange, 200, (long) text.length());

            OutputStream out = (OutputStream) getResponseBody.invoke(httpExchange);
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.close();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    private void handleCode(final String code) {
        try {
            String response = Browser.postExternal(
                    "https://login.live.com/oauth20_token.srf",
                    "client_id=" + CLIENT_ID + "&code=" + code + "&client_secret=" + CLIENT_SECRET + "&grant_type=authorization_code&redirect_uri=http://localhost:" + PORT,
                    false
            );

            AuthTokenResponse res = gson.fromJson(response, AuthTokenResponse.class);
            if (res == null) callback.accept(null);
            else callback.accept(res.refresh_token);
        } catch (Exception e) {
            e.printStackTrace();
        } finally {
            // libera el puerto para poder volver a usar .link / Add Microsoft
            new Thread(() -> {
                try {
                    stopServer();
                } catch (Exception ignored) {
                }
            }, "Tempu-AuthStop").start();
        }
    }

    private class AuthTokenResponse {
        @Expose
        @SerializedName("access_token")
        public String access_token;
        @Expose
        @SerializedName("refresh_token")
        public String refresh_token;
    }

    private class XblXstsResponse {
        @Expose
        @SerializedName("Token")
        public String Token;
        @Expose
        @SerializedName("DisplayClaims")
        public DisplayClaims DisplayClaims;

        private class DisplayClaims {
            @Expose
            @SerializedName("xui")
            private Claim[] xui;

            private class Claim {
                @Expose
                @SerializedName("uhs")
                private String uhs;
            }
        }
    }

    public class McResponse {
        @Expose
        @SerializedName("access_token")
        public String access_token;
    }

    public class ProfileResponse {
        @Expose
        @SerializedName("id")
        public String id;
        @Expose
        @SerializedName("name")
        public String name;
    }
    
    public static List<NameValuePair> parse(String query, java.nio.charset.Charset charset) {
        List<NameValuePair> result = new ArrayList<>();
        if (query == null || query.isEmpty()) {
            return result;
        }

        String[] pairs = query.split("&");
        for (String pair : pairs) {
            String[] keyValue = pair.split("=", 2);
            try {
                String key = URLDecoder.decode(keyValue[0], charset.name());
                String value = keyValue.length > 1 ? URLDecoder.decode(keyValue[1], charset.name()) : "";
                result.add(new NameValuePair(key, value));
            } catch (UnsupportedEncodingException e) {
                e.printStackTrace();
            }
        }

        return result;
    }
}