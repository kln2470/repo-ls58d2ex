package com.adventureprefix.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A one-time qualification purchased by a player. Not consumed until used; once any eligible
 * player activates it, the shared duration clock starts and all members expire together.
 */
public final class Entitlement {

    private final UUID owner;
    private int planId;
    private PlanType type;
    private Instant purchasedAt;
    private Instant activatedAt;   // null until first activation
    private Instant expiresAt;     // null until first activation
    private final List<UUID> members = new ArrayList<>(); // team members (excludes owner)
    private int editsAllowed;      // -1 => inherit from plan config

    public Entitlement(UUID owner, int planId, PlanType type, Instant purchasedAt) {
        this.owner = owner;
        this.planId = planId;
        this.type = type;
        this.purchasedAt = purchasedAt;
        this.editsAllowed = -1;
    }

    public UUID owner() {
        return owner;
    }

    public int planId() {
        return planId;
    }

    public void planId(int planId) {
        this.planId = planId;
    }

    public PlanType type() {
        return type;
    }

    public void type(PlanType type) {
        this.type = type;
    }

    public Instant purchasedAt() {
        return purchasedAt;
    }

    public void purchasedAt(Instant purchasedAt) {
        this.purchasedAt = purchasedAt;
    }

    public Instant activatedAt() {
        return activatedAt;
    }

    public void activatedAt(Instant activatedAt) {
        this.activatedAt = activatedAt;
    }

    public Instant expiresAt() {
        return expiresAt;
    }

    public void expiresAt(Instant expiresAt) {
        this.expiresAt = expiresAt;
    }

    public List<UUID> members() {
        return members;
    }

    public int editsAllowed() {
        return editsAllowed;
    }

    public void editsAllowed(int editsAllowed) {
        this.editsAllowed = editsAllowed;
    }

    public boolean activated() {
        return activatedAt != null;
    }

    public boolean expired(Instant now) {
        return expiresAt != null && !now.isBefore(expiresAt);
    }

    /** Owner plus members. */
    public List<UUID> eligiblePlayers() {
        List<UUID> all = new ArrayList<>();
        all.add(owner);
        all.addAll(members);
        return all;
    }

    public boolean isEligible(UUID player) {
        return owner.equals(player) || members.contains(player);
    }
}
