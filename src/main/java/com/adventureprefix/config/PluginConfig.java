package com.adventureprefix.config;

import com.adventureprefix.model.Plan;
import com.adventureprefix.model.PlanType;
import com.adventureprefix.model.PrefixDefinition;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.time.Period;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;

/** Parsed, typed view over config.yml + prefixes.yml. Rebuilt on reload. */
public final class PluginConfig {

    private String engineId = "native";
    private int lengthMin = 1;
    private int lengthMax = 12;
    private boolean widthMode = false;
    private boolean profanityFilter = false;
    private List<String> profanityWords = new ArrayList<>();
    private int editsAllowedDefault = 0;
    private double recustomizeDiscount = 0.5;
    private int scanIntervalMinutes = 10;
    private boolean notifyAdminsOnSubmit = true;

    private String storageType = "yaml";
    private String sqliteFile = "data.db";
    private String mysqlHost = "localhost";
    private int mysqlPort = 3306;
    private String mysqlDatabase = "adventureprefix";
    private String mysqlUsername = "root";
    private String mysqlPassword = "";
    private int mysqlPoolSize = 10;

    private final Map<Integer, Plan> plans = new LinkedHashMap<>();
    private final List<PrefixDefinition> prefixDefinitions = new ArrayList<>();

    public void load(FileConfiguration config, FileConfiguration prefixes, Logger logger) {
        engineId = config.getString("engine", "native").toLowerCase(Locale.ROOT);
        lengthMin = Math.max(1, config.getInt("length.min", 1));
        lengthMax = Math.max(lengthMin, config.getInt("length.max", 12));
        widthMode = config.getBoolean("length.width-mode", false);
        profanityFilter = config.getBoolean("length.profanity-filter", false);
        profanityWords = config.getStringList("length.profanity-words");
        editsAllowedDefault = Math.max(0, config.getInt("edits.allowed", 0));
        recustomizeDiscount = config.getDouble("pricing.recustomize-discount", 0.5);
        scanIntervalMinutes = Math.max(1, config.getInt("review.scan-interval-minutes", 10));
        notifyAdminsOnSubmit = config.getBoolean("review.notify-admins-on-submit", true);

        storageType = config.getString("storage.type", "yaml").toLowerCase(Locale.ROOT);
        sqliteFile = config.getString("storage.sqlite.file", "data.db");
        mysqlHost = config.getString("storage.mysql.host", "localhost");
        mysqlPort = config.getInt("storage.mysql.port", 3306);
        mysqlDatabase = config.getString("storage.mysql.database", "adventureprefix");
        mysqlUsername = config.getString("storage.mysql.username", "root");
        mysqlPassword = config.getString("storage.mysql.password", "");
        mysqlPoolSize = config.getInt("storage.mysql.pool-size", 10);

        plans.clear();
        ConfigurationSection plansSection = config.getConfigurationSection("plans");
        if (plansSection != null) {
            for (String key : plansSection.getKeys(false)) {
                ConfigurationSection s = plansSection.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                try {
                    int id = Integer.parseInt(key);
                    PlanType type = PlanType.valueOf(s.getString("type", "personal").toUpperCase(Locale.ROOT));
                    Period duration = Period.parse(s.getString("duration", "P3M"));
                    int size = s.getInt("size", type == PlanType.TEAM ? 5 : 1);
                    double price = s.getDouble("price", 0.0);
                    int edits = s.getInt("edits", editsAllowedDefault);
                    plans.put(id, new Plan(id, type, duration, size, price, edits));
                } catch (RuntimeException ex) {
                    logger.warning("Skipping invalid plan '" + key + "': " + ex.getMessage());
                }
            }
        }

        prefixDefinitions.clear();
        ConfigurationSection prefixSection = prefixes.getConfigurationSection("prefixes");
        if (prefixSection != null) {
            for (String key : prefixSection.getKeys(false)) {
                ConfigurationSection s = prefixSection.getConfigurationSection(key);
                if (s == null) {
                    continue;
                }
                int weight = s.getInt("weight", 0);
                String permission = s.getString("permission", "");
                String format = s.getString("format", "");
                prefixDefinitions.add(new PrefixDefinition(key, weight, permission, format));
            }
        }
    }

    public String engineId() {
        return engineId;
    }

    public void engineId(String engineId) {
        this.engineId = engineId;
    }

    public int lengthMin() {
        return lengthMin;
    }

    public int lengthMax() {
        return lengthMax;
    }

    public boolean widthMode() {
        return widthMode;
    }

    public boolean profanityFilter() {
        return profanityFilter;
    }

    public List<String> profanityWords() {
        return profanityWords;
    }

    public int editsAllowedDefault() {
        return editsAllowedDefault;
    }

    public double recustomizeDiscount() {
        return recustomizeDiscount;
    }

    public int scanIntervalMinutes() {
        return scanIntervalMinutes;
    }

    public boolean notifyAdminsOnSubmit() {
        return notifyAdminsOnSubmit;
    }

    public String storageType() {
        return storageType;
    }

    public String sqliteFile() {
        return sqliteFile;
    }

    public String mysqlHost() {
        return mysqlHost;
    }

    public int mysqlPort() {
        return mysqlPort;
    }

    public String mysqlDatabase() {
        return mysqlDatabase;
    }

    public String mysqlUsername() {
        return mysqlUsername;
    }

    public String mysqlPassword() {
        return mysqlPassword;
    }

    public int mysqlPoolSize() {
        return mysqlPoolSize;
    }

    public Map<Integer, Plan> plans() {
        return plans;
    }

    public Plan plan(int id) {
        return plans.get(id);
    }

    public List<PrefixDefinition> prefixDefinitions() {
        return prefixDefinitions;
    }
}
