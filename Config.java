package de.payeffects;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class Config {
    public boolean enabled = true;
    public boolean sounds = true;
    public boolean flash = true;
    public boolean shake = true;
    public double sparkleFrom = 100e6;
    public double fireworkFrom = 1e9;
    public double lightningFrom = 10e9;
    public double nukeFrom = 100e9;
    public List<String> patterns = new ArrayList<>(PayParser.DEFAULT_PATTERNS);

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("payeffects.json"); }
    public static Config INSTANCE = new Config();

    public static void load() {
        try {
            if (Files.exists(file())) {
                Config c = GSON.fromJson(Files.readString(file()), Config.class);
                if (c != null) INSTANCE = c;
                if (INSTANCE.patterns == null) INSTANCE.patterns = new ArrayList<>(PayParser.DEFAULT_PATTERNS);
            } else {
                save();
            }
        } catch (Exception e) {
            System.err.println("[PayEffects] Config konnte nicht geladen werden: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(INSTANCE));
        } catch (IOException e) {
            System.err.println("[PayEffects] Config konnte nicht gespeichert werden: " + e);
        }
    }

    /** 0 = nichts, 1 = Funken, 2 = Feuerwerk, 3 = Blitz, 4 = Atombombe. Unter 100M immer nichts. */
    public int tier(double amount) {
        if (amount < Math.max(100e6, sparkleFrom)) return 0;
        if (amount >= nukeFrom) return 4;
        if (amount >= lightningFrom) return 3;
        if (amount >= fireworkFrom) return 2;
        return 1;
    }
}
