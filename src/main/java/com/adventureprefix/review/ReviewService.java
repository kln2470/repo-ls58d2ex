package com.adventureprefix.review;

import com.adventureprefix.Permissions;
import com.adventureprefix.config.ConfigManager;
import com.adventureprefix.entitlement.EntitlementService;
import com.adventureprefix.model.CustomPrefix;
import com.adventureprefix.model.ReviewStatus;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Handles the admin post-moderation workflow: notifications, approve, reject. */
public final class ReviewService {

    public enum Result {
        OK,
        ALREADY_HANDLED,
        NOT_FOUND
    }

    private final ConfigManager configManager;
    private final EntitlementService entitlements;

    public ReviewService(ConfigManager configManager, EntitlementService entitlements) {
        this.configManager = configManager;
        this.entitlements = entitlements;
    }

    /** Pending submissions first (oldest first), then recently reviewed. */
    public List<CustomPrefix> queue() {
        List<CustomPrefix> all = entitlements.allCustomPrefixes();
        all.sort(Comparator
                .comparingInt((CustomPrefix c) -> c.status() == ReviewStatus.PENDING ? 0 : 1)
                .thenComparing(c -> c.submittedAt()));
        return all;
    }

    public void notifySubmission(Player player, String template) {
        if (!configManager.config().notifyAdminsOnSubmit()) {
            return;
        }
        for (Player admin : Bukkit.getOnlinePlayers()) {
            if (admin.hasPermission(Permissions.ADMIN)) {
                admin.sendMessage(configManager.messages().component("review.notify-submit",
                        "player", player.getName(), "preview", template));
            }
        }
    }

    public Result approve(UUID target, OfflinePlayer admin) {
        CustomPrefix cp = entitlements.customPrefixOf(target).orElse(null);
        if (cp == null) {
            return Result.NOT_FOUND;
        }
        if (cp.status() != ReviewStatus.PENDING) {
            return Result.ALREADY_HANDLED;
        }
        cp.status(ReviewStatus.APPROVED);
        cp.reviewer(admin.getUniqueId());
        cp.reviewedAt(Instant.now());
        entitlements.persistCustomPrefix(cp);

        Player online = Bukkit.getPlayer(target);
        if (online != null) {
            configManager.messages().send(online, "custom.approved-notice");
            configManager.sounds().play(online, "approved");
        }
        return Result.OK;
    }

    public Result reject(UUID target, OfflinePlayer admin, String reason) {
        CustomPrefix cp = entitlements.customPrefixOf(target).orElse(null);
        if (cp == null) {
            return Result.NOT_FOUND;
        }
        if (cp.status() != ReviewStatus.PENDING) {
            return Result.ALREADY_HANDLED;
        }
        cp.status(ReviewStatus.REJECTED);
        cp.reviewer(admin.getUniqueId());
        cp.reviewedAt(Instant.now());
        cp.rejectReason(reason);
        entitlements.persistCustomPrefix(cp);

        Player online = Bukkit.getPlayer(target);
        if (online != null) {
            configManager.messages().send(online, "custom.rejected-notice", "reason", reason);
            configManager.sounds().play(online, "rejected");
        }
        return Result.OK;
    }

    public Component renderPreview(OfflinePlayer player, String template) {
        return configManager.text().render(player, template);
    }
}
