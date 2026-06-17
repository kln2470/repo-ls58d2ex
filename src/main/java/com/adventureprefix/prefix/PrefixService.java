package com.adventureprefix.prefix;

import com.adventureprefix.config.ConfigManager;
import com.adventureprefix.entitlement.EntitlementService;
import com.adventureprefix.model.PrefixDefinition;
import net.kyori.adventure.text.Component;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.util.Optional;

/**
 * Resolves the effective prefix for a player: an active custom prefix takes priority, otherwise
 * the highest-weight permission-based group prefix, otherwise none.
 */
public final class PrefixService {

    private final ConfigManager configManager;
    private final EntitlementService entitlements;

    public PrefixService(ConfigManager configManager, EntitlementService entitlements) {
        this.configManager = configManager;
        this.entitlements = entitlements;
    }

    /** The raw template (custom or group) for a player, or empty. */
    public Optional<String> effectiveTemplate(OfflinePlayer player) {
        Optional<String> custom = entitlements.effectiveCustomTemplate(player.getUniqueId());
        if (custom.isPresent()) {
            return custom;
        }
        if (player instanceof Player online) {
            return groupTemplate(online);
        }
        return Optional.empty();
    }

    private Optional<String> groupTemplate(Player player) {
        PrefixDefinition best = null;
        for (PrefixDefinition def : configManager.config().prefixDefinitions()) {
            if (def.permission() != null && !def.permission().isBlank()
                    && player.hasPermission(def.permission())) {
                if (best == null || def.weight() > best.weight()) {
                    best = def;
                }
            }
        }
        return best == null ? Optional.empty() : Optional.of(best.format());
    }

    /** Rendered prefix component (PAPI resolved), or empty component if none. */
    public Component render(OfflinePlayer player) {
        Optional<String> template = effectiveTemplate(player);
        return template.map(s -> configManager.text().render(player, s)).orElse(Component.empty());
    }
}
