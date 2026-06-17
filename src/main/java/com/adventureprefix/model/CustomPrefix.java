package com.adventureprefix.model;

import java.time.Instant;
import java.util.UUID;

/**
 * A player's custom prefix submission. Goes live immediately (post-moderation); the review
 * status only records whether an admin has confirmed or rejected it.
 */
public final class CustomPrefix {

    private final UUID player;
    private UUID entitlementOwner;   // which entitlement this belongs to
    private String template;         // raw, stored verbatim (plain text, lossless)
    private ReviewStatus status;
    private Instant submittedAt;
    private UUID reviewer;           // null until reviewed
    private Instant reviewedAt;      // null until reviewed
    private String rejectReason;     // null unless rejected
    private int editsUsed;
    private boolean adminOverride;   // set directly by an admin; bypasses entitlement gating

    public CustomPrefix(UUID player, UUID entitlementOwner, String template, Instant submittedAt) {
        this.player = player;
        this.entitlementOwner = entitlementOwner;
        this.template = template;
        this.submittedAt = submittedAt;
        this.status = ReviewStatus.PENDING;
        this.editsUsed = 0;
    }

    public UUID player() {
        return player;
    }

    public UUID entitlementOwner() {
        return entitlementOwner;
    }

    public void entitlementOwner(UUID entitlementOwner) {
        this.entitlementOwner = entitlementOwner;
    }

    public String template() {
        return template;
    }

    public void template(String template) {
        this.template = template;
    }

    public ReviewStatus status() {
        return status;
    }

    public void status(ReviewStatus status) {
        this.status = status;
    }

    public Instant submittedAt() {
        return submittedAt;
    }

    public void submittedAt(Instant submittedAt) {
        this.submittedAt = submittedAt;
    }

    public UUID reviewer() {
        return reviewer;
    }

    public void reviewer(UUID reviewer) {
        this.reviewer = reviewer;
    }

    public Instant reviewedAt() {
        return reviewedAt;
    }

    public void reviewedAt(Instant reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    public String rejectReason() {
        return rejectReason;
    }

    public void rejectReason(String rejectReason) {
        this.rejectReason = rejectReason;
    }

    public int editsUsed() {
        return editsUsed;
    }

    public void editsUsed(int editsUsed) {
        this.editsUsed = editsUsed;
    }

    public boolean adminOverride() {
        return adminOverride;
    }

    public void adminOverride(boolean adminOverride) {
        this.adminOverride = adminOverride;
    }

    /** Whether this prefix should currently be displayed (post-moderation: pending & approved show). */
    public boolean visible() {
        return status != ReviewStatus.REJECTED;
    }
}
