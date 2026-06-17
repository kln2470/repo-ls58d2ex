package com.adventureprefix.config;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

/** Plays per-event sounds defined in sounds.yml (fully configurable, can be disabled). */
public final class SoundManager {

    private record Entry(String key, float volume, float pitch) {
    }

    private boolean enabled = true;
    private final Map<String, Entry> sounds = new HashMap<>();

    public void load(FileConfiguration config) {
        sounds.clear();
        enabled = config.getBoolean("enabled", true);
        ConfigurationSection section = config.getConfigurationSection("sounds");
        if (section == null) {
            return;
        }
        for (String event : section.getKeys(false)) {
            ConfigurationSection s = section.getConfigurationSection(event);
            if (s == null) {
                continue;
            }
            String key = s.getString("sound", "");
            float volume = (float) s.getDouble("volume", 1.0);
            float pitch = (float) s.getDouble("pitch", 1.0);
            sounds.put(event, new Entry(key, volume, pitch));
        }
    }

    public void play(Player player, String event) {
        if (!enabled || player == null) {
            return;
        }
        Entry entry = sounds.get(event);
        if (entry == null || entry.key() == null || entry.key().isBlank()) {
            return;
        }
        Key key = Key.key(entry.key());
        player.playSound(Sound.sound(key, Sound.Source.MASTER, entry.volume(), entry.pitch()));
    }
}
