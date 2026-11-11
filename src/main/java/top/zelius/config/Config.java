package top.zelius.config;

import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;

public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public final File file;

    public Config(File pathToFile) {
        this.file = pathToFile;

        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public String getName() {
        return file.getName().replace(".json", "");
    }

    public JsonObject getData() {
        JsonParser jsonParser = new JsonParser();
        try (FileReader reader = new FileReader(file)) {
            JsonElement obj = jsonParser.parse(reader);
            return obj.isJsonObject() ? obj.getAsJsonObject() : null;
        } catch (JsonSyntaxException | IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void save(JsonObject data) {
        data.addProperty("creationTime", new SimpleDateFormat("HH:mm:ss").format(new Date()));

        // se escribe a un temporal y se reemplaza: si el juego se cierra a la mitad no queda un json roto
        File tmp = new File(file.getPath() + ".tmp");
        try {
            Files.write(tmp.toPath(), GSON.toJson(data).getBytes(StandardCharsets.UTF_8));
            Files.move(tmp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            e.printStackTrace();
            tmp.delete();
        }
    }
}
