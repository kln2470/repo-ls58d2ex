package com.adventureprefix.storage;

import com.adventureprefix.model.CustomPrefix;
import com.adventureprefix.model.Entitlement;
import com.adventureprefix.model.PlanType;
import com.adventureprefix.model.ReviewStatus;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * YAML-backed storage (default). Templates are stored verbatim; YamlConfiguration handles
 * quoting/escaping so colour markup round-trips losslessly.
 */
public final class YamlStorage implements StorageProvider {

    private final File entitlementsFile;
    private final File customPrefixFile;
    private YamlConfiguration entitlements;
    private YamlConfiguration customPrefixes;

    public YamlStorage(File dataFolder) {
        this.entitlementsFile = new File(dataFolder, "entitlements.yml");
        this.customPrefixFile = new File(dataFolder, "customprefix.yml");
    }

    @Override
    public void init() {
        entitlementsFile.getParentFile().mkdirs();
        entitlements = YamlConfiguration.loadConfiguration(entitlementsFile);
        customPrefixes = YamlConfiguration.loadConfiguration(customPrefixFile);
    }

    @Override
    public void close() {
        // nothing to release
    }

    private void save(YamlConfiguration config, File file) {
        try {
            config.save(file);
        } catch (IOException ex) {
            throw new StorageException("save " + file.getName(), ex);
        }
    }

    @Override
    public synchronized void saveEntitlement(Entitlement e) {
        String key = e.owner().toString();
        ConfigurationSection s = entitlements.createSection(key);
        s.set("plan", e.planId());
        s.set("type", e.type().name());
        s.set("purchased", e.purchasedAt().toEpochMilli());
        s.set("activated", e.activatedAt() == null ? null : e.activatedAt().toEpochMilli());
        s.set("expires", e.expiresAt() == null ? null : e.expiresAt().toEpochMilli());
        List<String> members = new ArrayList<>();
        e.members().forEach(m -> members.add(m.toString()));
        s.set("members", members);
        s.set("edits-allowed", e.editsAllowed());
        save(entitlements, entitlementsFile);
    }

    @Override
    public synchronized Optional<Entitlement> getEntitlement(UUID owner) {
        ConfigurationSection s = entitlements.getConfigurationSection(owner.toString());
        if (s == null) {
            return Optional.empty();
        }
        return Optional.of(readEntitlement(owner, s));
    }

    @Override
    public synchronized Collection<Entitlement> getAllEntitlements() {
        List<Entitlement> list = new ArrayList<>();
        for (String key : entitlements.getKeys(false)) {
            ConfigurationSection s = entitlements.getConfigurationSection(key);
            if (s != null) {
                list.add(readEntitlement(UUID.fromString(key), s));
            }
        }
        return list;
    }

    @Override
    public synchronized void deleteEntitlement(UUID owner) {
        entitlements.set(owner.toString(), null);
        save(entitlements, entitlementsFile);
    }

    private Entitlement readEntitlement(UUID owner, ConfigurationSection s) {
        Entitlement e = new Entitlement(owner, s.getInt("plan"),
                PlanType.valueOf(s.getString("type", "PERSONAL")),
                Instant.ofEpochMilli(s.getLong("purchased")));
        if (s.contains("activated") && s.get("activated") != null) {
            e.activatedAt(Instant.ofEpochMilli(s.getLong("activated")));
        }
        if (s.contains("expires") && s.get("expires") != null) {
            e.expiresAt(Instant.ofEpochMilli(s.getLong("expires")));
        }
        for (String m : s.getStringList("members")) {
            e.members().add(UUID.fromString(m));
        }
        e.editsAllowed(s.getInt("edits-allowed", -1));
        return e;
    }

    @Override
    public synchronized void saveCustomPrefix(CustomPrefix c) {
        ConfigurationSection s = customPrefixes.createSection(c.player().toString());
        s.set("owner", c.entitlementOwner().toString());
        s.set("template", c.template());
        s.set("status", c.status().name());
        s.set("submitted", c.submittedAt().toEpochMilli());
        s.set("reviewer", c.reviewer() == null ? null : c.reviewer().toString());
        s.set("reviewed", c.reviewedAt() == null ? null : c.reviewedAt().toEpochMilli());
        s.set("reject-reason", c.rejectReason());
        s.set("edits-used", c.editsUsed());
        s.set("admin-override", c.adminOverride());
        save(customPrefixes, customPrefixFile);
    }

    @Override
    public synchronized Optional<CustomPrefix> getCustomPrefix(UUID player) {
        ConfigurationSection s = customPrefixes.getConfigurationSection(player.toString());
        if (s == null) {
            return Optional.empty();
        }
        return Optional.of(readCustomPrefix(player, s));
    }

    @Override
    public synchronized Collection<CustomPrefix> getAllCustomPrefixes() {
        List<CustomPrefix> list = new ArrayList<>();
        for (String key : customPrefixes.getKeys(false)) {
            ConfigurationSection s = customPrefixes.getConfigurationSection(key);
            if (s != null) {
                list.add(readCustomPrefix(UUID.fromString(key), s));
            }
        }
        return list;
    }

    @Override
    public synchronized void deleteCustomPrefix(UUID player) {
        customPrefixes.set(player.toString(), null);
        save(customPrefixes, customPrefixFile);
    }

    private CustomPrefix readCustomPrefix(UUID player, ConfigurationSection s) {
        CustomPrefix c = new CustomPrefix(player,
                UUID.fromString(s.getString("owner")),
                s.getString("template", ""),
                Instant.ofEpochMilli(s.getLong("submitted")));
        c.status(ReviewStatus.valueOf(s.getString("status", "PENDING")));
        String reviewer = s.getString("reviewer");
        if (reviewer != null) {
            c.reviewer(UUID.fromString(reviewer));
        }
        if (s.contains("reviewed") && s.get("reviewed") != null) {
            c.reviewedAt(Instant.ofEpochMilli(s.getLong("reviewed")));
        }
        c.rejectReason(s.getString("reject-reason"));
        c.editsUsed(s.getInt("edits-used", 0));
        c.adminOverride(s.getBoolean("admin-override", false));
        return c;
    }
}
