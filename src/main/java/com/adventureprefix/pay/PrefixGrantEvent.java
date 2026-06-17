package com.adventureprefix.pay;

import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;

import java.util.UUID;

/** Fired when an entitlement is granted (e.g. after a successful AdventurePay payment). */
public final class PrefixGrantEvent extends Event {

    private static final HandlerList HANDLERS = new HandlerList();

    private final UUID owner;
    private final int planId;
    private final boolean renew;

    public PrefixGrantEvent(UUID owner, int planId, boolean renew) {
        this.owner = owner;
        this.planId = planId;
        this.renew = renew;
    }

    public UUID owner() {
        return owner;
    }

    public int planId() {
        return planId;
    }

    public boolean renew() {
        return renew;
    }

    @Override
    public HandlerList getHandlers() {
        return HANDLERS;
    }

    public static HandlerList getHandlerList() {
        return HANDLERS;
    }
}
