package com.adventureprefix.papi;

import com.adventureprefix.entitlement.EntitlementService;
import com.adventureprefix.model.Entitlement;
import com.adventureprefix.prefix.PrefixService;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.OfflinePlayer;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * Exposes prefix data to other plugins via PlaceholderAPI:
 * <ul>
 *     <li>{@code %adventureprefix_prefix%} - legacy (&sect;) coloured string</li>
 *     <li>{@code %adventureprefix_prefix_mini%} - MiniMessage string</li>
 *     <li>{@code %adventureprefix_prefix_plain%} - plain text</li>
 *     <li>{@code %adventureprefix_prefix_raw%} - raw template</li>
 *     <li>{@code %adventureprefix_eligible%}, {@code _plan%}, {@code _remaining_days%}</li>
 * </ul>
 */
public final class PrefixExpansion extends PlaceholderExpansion {

    private final PrefixService prefixService;
    private final EntitlementService entitlements;
    private final String version;

    public PrefixExpansion(PrefixService prefixService, EntitlementService entitlements, String version) {
        this.prefixService = prefixService;
        this.entitlements = entitlements;
        this.version = version;
    }

    @Override
    public String getIdentifier() {
        return "adventureprefix";
    }

    @Override
    public String getAuthor() {
        return "AdventurePrefix";
    }

    @Override
    public String getVersion() {
        return version;
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer player, String params) {
        if (player == null || params == null) {
            return "";
        }
        switch (params.toLowerCase()) {
            case "prefix" -> {
                Component c = prefixService.render(player);
                return LegacyComponentSerializer.legacySection().serialize(c);
            }
            case "prefix_mini" -> {
                return MiniMessage.miniMessage().serialize(prefixService.render(player));
            }
            case "prefix_plain" -> {
                return PlainTextComponentSerializer.plainText().serialize(prefixService.render(player));
            }
            case "prefix_raw" -> {
                return prefixService.effectiveTemplate(player).orElse("");
            }
            case "eligible" -> {
                return String.valueOf(entitlements.isEligible(player.getUniqueId()));
            }
            case "plan" -> {
                return entitlements.entitlementForPlayer(player.getUniqueId())
                        .map(e -> String.valueOf(e.planId())).orElse("");
            }
            case "remaining_days" -> {
                Optional<Entitlement> e = entitlements.entitlementForPlayer(player.getUniqueId());
                Instant now = Instant.now();
                if (e.isPresent() && e.get().activated() && !e.get().expired(now)) {
                    return String.valueOf(Duration.between(now, e.get().expiresAt()).toDays());
                }
                return "";
            }
            default -> {
                return null;
            }
        }
    }
}
