package com.adventureprefix.config;

import com.adventureprefix.text.TextService;
import net.kyori.adventure.text.Component;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.List;

/** Loads messages.yml and renders messages (with {placeholder} substitution) into components. */
public final class Messages {

    private final TextService text;
    private FileConfiguration config;

    public Messages(TextService text) {
        this.text = text;
    }

    public void load(FileConfiguration config) {
        this.config = config;
    }

    private String raw(String key) {
        return config.getString(key, key);
    }

    private String substitute(String value, String... kv) {
        String s = value.replace("{prefix}", config.getString("prefix", ""));
        for (int i = 0; i + 1 < kv.length; i += 2) {
            s = s.replace("{" + kv[i] + "}", kv[i + 1] == null ? "" : kv[i + 1]);
        }
        return s;
    }

    /** Render a message key into a component (no PAPI). */
    public Component component(String key, String... kv) {
        return text.render(substitute(raw(key), kv));
    }

    /** Render a message key resolving PAPI for the given player. */
    public Component component(OfflinePlayer player, String key, String... kv) {
        return text.render(player, substitute(raw(key), kv));
    }

    public List<Component> lines(String key, String... kv) {
        List<Component> out = new ArrayList<>();
        for (String line : config.getStringList(key)) {
            out.add(text.render(substitute(line, kv)));
        }
        return out;
    }

    public String plain(String key) {
        return raw(key);
    }

    public void send(CommandSender sender, String key, String... kv) {
        sender.sendMessage(component(key, kv));
    }

    public void sendPapi(CommandSender sender, OfflinePlayer player, String key, String... kv) {
        sender.sendMessage(component(player, key, kv));
    }
}
