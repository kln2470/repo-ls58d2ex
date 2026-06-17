package com.adventureprefix.config;

import com.adventureprefix.papi.PapiResolver;
import com.adventureprefix.storage.MySqlStorage;
import com.adventureprefix.storage.SqliteStorage;
import com.adventureprefix.storage.StorageProvider;
import com.adventureprefix.storage.YamlStorage;
import com.adventureprefix.text.MiniMessageEngine;
import com.adventureprefix.text.NativeTextEngine;
import com.adventureprefix.text.TextEngine;
import com.adventureprefix.text.TextService;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.util.Locale;

/** Loads/holds all configuration and the derived services. Supports hot reload. */
public final class ConfigManager {

    private final JavaPlugin plugin;
    private final PapiResolver papi;

    private final NativeTextEngine nativeEngine = new NativeTextEngine();
    private final MiniMessageEngine miniMessageEngine = new MiniMessageEngine();

    private final PluginConfig config = new PluginConfig();
    private final TextService textService;
    private final Messages messages;
    private final SoundManager sounds = new SoundManager();

    public ConfigManager(JavaPlugin plugin, PapiResolver papi) {
        this.plugin = plugin;
        this.papi = papi;
        this.textService = new TextService(nativeEngine, papi);
        this.messages = new Messages(textService);
    }

    public void load() {
        saveDefault("config.yml");
        saveDefault("prefixes.yml");
        saveDefault("messages.yml");
        saveDefault("sounds.yml");

        YamlConfiguration mainCfg = read("config.yml");
        YamlConfiguration prefixesCfg = read("prefixes.yml");
        YamlConfiguration messagesCfg = read("messages.yml");
        YamlConfiguration soundsCfg = read("sounds.yml");

        config.load(mainCfg, prefixesCfg, plugin.getLogger());
        messages.load(messagesCfg);
        sounds.load(soundsCfg);
        textService.engine(engineFor(config.engineId()));
    }

    public void reload() {
        load();
    }

    private void saveDefault(String name) {
        File file = new File(plugin.getDataFolder(), name);
        if (!file.exists()) {
            plugin.saveResource(name, false);
        }
    }

    private YamlConfiguration read(String name) {
        return YamlConfiguration.loadConfiguration(new File(plugin.getDataFolder(), name));
    }

    public TextEngine engineFor(String id) {
        if ("minimessage".equalsIgnoreCase(id)) {
            return miniMessageEngine;
        }
        return nativeEngine;
    }

    /** Switch the active engine at runtime. Returns false for an unknown id. */
    public boolean setEngine(String id) {
        String normalized = id.toLowerCase(Locale.ROOT);
        if (!normalized.equals("native") && !normalized.equals("minimessage")) {
            return false;
        }
        config.engineId(normalized);
        textService.engine(engineFor(normalized));
        return true;
    }

    public StorageProvider createStorage() {
        return switch (config.storageType()) {
            case "sqlite" -> new SqliteStorage(new File(plugin.getDataFolder(), config.sqliteFile()));
            case "mysql" -> new MySqlStorage(config.mysqlHost(), config.mysqlPort(), config.mysqlDatabase(),
                    config.mysqlUsername(), config.mysqlPassword(), config.mysqlPoolSize());
            default -> new YamlStorage(plugin.getDataFolder());
        };
    }

    public PluginConfig config() {
        return config;
    }

    public TextService text() {
        return textService;
    }

    public Messages messages() {
        return messages;
    }

    public SoundManager sounds() {
        return sounds;
    }

    public PapiResolver papi() {
        return papi;
    }
}
