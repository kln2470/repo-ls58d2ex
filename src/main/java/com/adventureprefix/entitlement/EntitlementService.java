package com.adventureprefix.entitlement;

import com.adventureprefix.config.ConfigManager;
import com.adventureprefix.model.CustomPrefix;
import com.adventureprefix.model.Entitlement;
import com.adventureprefix.model.Plan;
import com.adventureprefix.model.PlanType;
import com.adventureprefix.model.ReviewStatus;
import com.adventureprefix.storage.StorageProvider;
import com.adventureprefix.text.PrefixValidator;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.time.Instant;
import java.time.Period;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Owns entitlements and custom prefixes: granting, activation, validation, edits, and expiry.
 * Caches are authoritative in memory and written through to the {@link StorageProvider}.
 */
public final class EntitlementService {

    private final ConfigManager configManager;
    private StorageProvider storage;

    private final Map<UUID, Entitlement> entitlements = new ConcurrentHashMap<>();
    private final Map<UUID, CustomPrefix> customPrefixes = new ConcurrentHashMap<>();
    private final Map<UUID, UUID> memberToOwner = new ConcurrentHashMap<>();

    public EntitlementService(ConfigManager configManager) {
        this.configManager = configManager;
    }

    public void bindStorage(StorageProvider storage) {
        this.storage = storage;
    }

    public void loadFromStorage() {
        entitlements.clear();
        customPrefixes.clear();
        memberToOwner.clear();
        for (Entitlement e : storage.getAllEntitlements()) {
            entitlements.put(e.owner(), e);
            indexMembers(e);
        }
        for (CustomPrefix c : storage.getAllCustomPrefixes()) {
            customPrefixes.put(c.player(), c);
        }
    }

    private void indexMembers(Entitlement e) {
        for (UUID m : e.members()) {
            memberToOwner.put(m, e.owner());
        }
    }

    /* ----------------------------- grant / revoke ----------------------------- */

    public boolean grant(UUID owner, int planId, boolean renew) {
        Plan plan = configManager.config().plan(planId);
        if (plan == null) {
            return false;
        }
        Instant now = Instant.now();
        Entitlement e = entitlements.get(owner);
        if (e == null) {
            e = new Entitlement(owner, planId, plan.type(), now);
            entitlements.put(owner, e);
        } else {
            e.planId(planId);
            e.type(plan.type());
            if (renew && e.activated()) {
                Instant base = e.expired(now) ? now : e.expiresAt();
                e.expiresAt(expiryFrom(base, plan.duration()));
            }
        }
        storage.saveEntitlement(e);
        return true;
    }

    public void revoke(UUID owner) {
        Entitlement e = entitlements.remove(owner);
        if (e != null) {
            for (UUID p : e.eligiblePlayers()) {
                memberToOwner.remove(p);
                CustomPrefix cp = customPrefixes.remove(p);
                if (cp != null) {
                    storage.deleteCustomPrefix(p);
                }
            }
            storage.deleteEntitlement(owner);
        }
    }

    /* ----------------------------- queries ----------------------------- */

    public Optional<Entitlement> entitlementOf(UUID owner) {
        return Optional.ofNullable(entitlements.get(owner));
    }

    /** Find the entitlement a player is eligible under (as owner or team member). */
    public Optional<Entitlement> entitlementForPlayer(UUID player) {
        Entitlement own = entitlements.get(player);
        if (own != null) {
            return Optional.of(own);
        }
        UUID owner = memberToOwner.get(player);
        return owner == null ? Optional.empty() : Optional.ofNullable(entitlements.get(owner));
    }

    public Optional<CustomPrefix> customPrefixOf(UUID player) {
        return Optional.ofNullable(customPrefixes.get(player));
    }

    public List<CustomPrefix> allCustomPrefixes() {
        return new ArrayList<>(customPrefixes.values());
    }

    /** The template to display for a player, or empty if none should show. */
    public Optional<String> effectiveCustomTemplate(UUID player) {
        CustomPrefix cp = customPrefixes.get(player);
        if (cp == null || !cp.visible()) {
            return Optional.empty();
        }
        if (cp.adminOverride()) {
            return Optional.of(cp.template());
        }
        Optional<Entitlement> e = entitlementForPlayer(player);
        if (e.isEmpty() || !e.get().activated() || e.get().expired(Instant.now())) {
            return Optional.empty();
        }
        return Optional.of(cp.template());
    }

    public boolean isEligible(UUID player) {
        Optional<Entitlement> e = entitlementForPlayer(player);
        return e.isPresent() && !e.get().expired(Instant.now());
    }

    /* ----------------------------- set / clear ----------------------------- */

    public SetResult setCustomPrefix(UUID player, String template) {
        Optional<Entitlement> opt = entitlementForPlayer(player);
        if (opt.isEmpty()) {
            return SetResult.NO_ENTITLEMENT;
        }
        Entitlement e = opt.get();
        Instant now = Instant.now();
        if (e.activated() && e.expired(now)) {
            return SetResult.NO_ENTITLEMENT;
        }

        PrefixValidator validator = new PrefixValidator(configManager.config());
        switch (validator.validate(template)) {
            case TOO_SHORT -> {
                return SetResult.TOO_SHORT;
            }
            case TOO_LONG -> {
                return SetResult.TOO_LONG;
            }
            case ILLEGAL -> {
                return SetResult.ILLEGAL;
            }
            case PROFANITY -> {
                return SetResult.PROFANITY;
            }
            default -> {
            }
        }

        int allowedEdits = e.editsAllowed() >= 0
                ? e.editsAllowed()
                : configManager.config().plan(e.planId()).edits();

        CustomPrefix existing = customPrefixes.get(player);
        int editsUsed;
        if (existing == null) {
            editsUsed = 0; // first ever set, free
        } else if (existing.status() == ReviewStatus.REJECTED) {
            editsUsed = existing.editsUsed(); // resubmit after rejection is free
        } else {
            if (existing.editsUsed() >= allowedEdits) {
                return SetResult.LOCKED;
            }
            editsUsed = existing.editsUsed() + 1;
        }

        CustomPrefix cp = new CustomPrefix(player, e.owner(), template, now);
        cp.status(ReviewStatus.PENDING);
        cp.editsUsed(editsUsed);
        customPrefixes.put(player, cp);
        storage.saveCustomPrefix(cp);

        if (!e.activated()) {
            e.activatedAt(now);
            e.expiresAt(expiryFrom(now, configManager.config().plan(e.planId()).duration()));
            storage.saveEntitlement(e);
        }
        return SetResult.SUCCESS;
    }

    /** Admin override: set a player's displayed prefix directly, bypassing entitlement gating. */
    public SetResult setAdminPrefix(UUID player, UUID admin, String template) {
        PrefixValidator validator = new PrefixValidator(configManager.config());
        switch (validator.validate(template)) {
            case TOO_SHORT -> {
                return SetResult.TOO_SHORT;
            }
            case TOO_LONG -> {
                return SetResult.TOO_LONG;
            }
            case ILLEGAL -> {
                return SetResult.ILLEGAL;
            }
            case PROFANITY -> {
                return SetResult.PROFANITY;
            }
            default -> {
            }
        }
        CustomPrefix cp = new CustomPrefix(player, player, template, Instant.now());
        cp.status(ReviewStatus.APPROVED);
        cp.reviewer(admin);
        cp.reviewedAt(Instant.now());
        cp.adminOverride(true);
        customPrefixes.put(player, cp);
        storage.saveCustomPrefix(cp);
        return SetResult.SUCCESS;
    }

    public void clearCustomPrefix(UUID player) {
        CustomPrefix cp = customPrefixes.remove(player);
        if (cp != null) {
            storage.deleteCustomPrefix(player);
        }
    }

    /* ----------------------------- team ----------------------------- */

    public boolean addTeamMember(UUID owner, UUID member) {
        Entitlement e = entitlements.get(owner);
        if (e == null || e.type() != PlanType.TEAM) {
            return false;
        }
        int max = Math.max(0, configManager.config().plan(e.planId()).size() - 1);
        if (e.members().size() >= max || e.members().contains(member) || owner.equals(member)) {
            return false;
        }
        e.members().add(member);
        memberToOwner.put(member, owner);
        storage.saveEntitlement(e);
        return true;
    }

    public boolean removeTeamMember(UUID owner, UUID member) {
        Entitlement e = entitlements.get(owner);
        if (e == null || !e.members().remove(member)) {
            return false;
        }
        memberToOwner.remove(member);
        clearCustomPrefix(member);
        storage.saveEntitlement(e);
        return true;
    }

    /* ----------------------------- review hooks ----------------------------- */

    public void persistCustomPrefix(CustomPrefix cp) {
        customPrefixes.put(cp.player(), cp);
        storage.saveCustomPrefix(cp);
    }

    /* ----------------------------- expiry ----------------------------- */

    /** Remove expired entitlements and their custom prefixes; notify online players. */
    public void expireScan() {
        Instant now = Instant.now();
        List<UUID> expiredOwners = new ArrayList<>();
        for (Entitlement e : entitlements.values()) {
            if (e.activated() && e.expired(now)) {
                expiredOwners.add(e.owner());
            }
        }
        for (UUID owner : expiredOwners) {
            Entitlement e = entitlements.remove(owner);
            if (e == null) {
                continue;
            }
            for (UUID p : e.eligiblePlayers()) {
                memberToOwner.remove(p);
                if (customPrefixes.remove(p) != null) {
                    storage.deleteCustomPrefix(p);
                }
                Player online = Bukkit.getPlayer(p);
                if (online != null) {
                    configManager.messages().send(online, "custom.expired-notice");
                    configManager.sounds().play(online, "expired");
                }
            }
            storage.deleteEntitlement(owner);
        }
    }

    private static Instant expiryFrom(Instant start, Period duration) {
        return start.atZone(ZoneOffset.UTC).plus(duration).toInstant();
    }
}
