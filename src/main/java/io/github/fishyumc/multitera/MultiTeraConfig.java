package io.github.fishyumc.multitera;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class MultiTeraConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static MultiTeraConfig instance = new MultiTeraConfig();

    /** Master switch. When false, Terastallization behaves exactly like Mega Showdown / Cobblemon. */
    public boolean enabled = true;
    /** How many times one side may Terastallize in a single battle. 0 or less means no limit. */
    public int maxTerastallizationsPerBattle = 6;
    /** Allow both of your Pokemon to Terastallize in the same turn of a double battle. */
    public boolean allowSameTurn = true;
    /** Only players get the extra Terastallizations; NPC trainers and wild Pokemon keep the one-per-battle rule. */
    public boolean playersOnly = true;
    /** Tera Orb charge used by every Terastallization after the first one in a battle (Mega Showdown uses 10 out of 100). */
    public int extraTeraOrbCost = 0;

    public static MultiTeraConfig get() {
        return instance;
    }

    public static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("multitera.json");
    }

    public static void load() {
        Path file = path();
        MultiTeraConfig loaded = null;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                loaded = GSON.fromJson(reader, MultiTeraConfig.class);
            } catch (Exception e) {
                MultiTera.LOGGER.error("Could not read {}, using defaults", file, e);
            }
        }
        instance = loaded != null ? loaded : new MultiTeraConfig();
        instance.extraTeraOrbCost = Math.max(0, Math.min(100, instance.extraTeraOrbCost));
        save();
    }

    public static void save() {
        try {
            Files.createDirectories(path().getParent());
            try (Writer writer = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            MultiTera.LOGGER.error("Could not write {}", path(), e);
        }
    }

    /** The part of the config the battle simulator needs. */
    public String toShowdownJson() {
        JsonObject json = new JsonObject();
        json.addProperty("enabled", enabled);
        json.addProperty("maxPerBattle", maxTerastallizationsPerBattle);
        json.addProperty("sameTurn", allowSameTurn);
        json.addProperty("playersOnly", playersOnly);
        return GSON.toJson(json);
    }
}
