package com.milo.client.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.milo.client.gui.ClickGuiScreen;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Speichert Profile unter config/milo/<profil>.json. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private Config() { }

    private static Path file(String profile) {
        return FabricLoader.getInstance().getConfigDir().resolve("milo").resolve(profile + ".json");
    }

    public static void save(String profile) {
        JsonObject root = new JsonObject();
        for (Module m : Modules.ALL) {
            JsonObject o = new JsonObject();
            o.addProperty("enabled", m.isEnabled() && m.persistent());
            o.addProperty("key", m.key);
            for (Setting s : m.settings) {
                JsonElement value = s.save();
                if (value != null) o.add("s:" + s.name, value);
            }
            root.add(m.name, o);
        }
        root.add("layout2", ClickGuiScreen.savePanels());
        try {
            Files.createDirectories(file(profile).getParent());
            Files.writeString(file(profile), GSON.toJson(root));
        } catch (IOException e) {
            Notifier.push("Speichern fehlgeschlagen: " + e.getMessage());
        }
    }

    public static void load(String profile) {
        if (!Files.exists(file(profile))) return;
        try {
            JsonObject root = JsonParser.parseString(Files.readString(file(profile))).getAsJsonObject();
            for (Module m : Modules.ALL) {
                if (!root.has(m.name)) continue;
                JsonObject o = root.getAsJsonObject(m.name);
                for (Setting s : m.settings) {
                    if (o.has("s:" + s.name)) s.load(o.get("s:" + s.name));
                }
                if (o.has("key")) m.key = o.get("key").getAsInt();
                if (o.has("enabled") && m.persistent()) m.setEnabled(o.get("enabled").getAsBoolean());
            }
            if (root.has("layout2")) ClickGuiScreen.loadPanels(root.getAsJsonObject("layout2"));
        } catch (IOException | RuntimeException e) {
            Notifier.push("Config defekt: " + e.getMessage());
        }
    }
}
