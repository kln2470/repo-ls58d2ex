package com.adventureprefix.papi;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

/** Resolves PlaceholderAPI placeholders when PAPI is installed; otherwise returns text unchanged. */
public final class PapiResolver {

    private boolean enabled;

    public void detect() {
        this.enabled = Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null;
    }

    public boolean enabled() {
        return enabled;
    }

    public String resolve(OfflinePlayer player, String text) {
        if (!enabled || player == null || text == null || text.indexOf('%') < 0) {
            return text;
        }
        return PlaceholderAPI.setPlaceholders(player, text);
    }
}
