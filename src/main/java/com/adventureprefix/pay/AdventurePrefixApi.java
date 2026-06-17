package com.adventureprefix.pay;

import java.util.UUID;

/**
 * Public service interface for payment integrations (e.g. AdventurePay). Registered with the
 * Bukkit {@code ServicesManager}. Prices are owned by AdventurePrefix config; AdventurePay charges
 * the player and then calls {@link #grant} (or runs the console command {@code /aprefix grant}).
 */
public interface AdventurePrefixApi {

    /** Grant (or, if {@code renew}, extend) a plan entitlement to a player. */
    boolean grant(UUID owner, int planId, boolean renew);

    void revoke(UUID owner);

    boolean isEligible(UUID player);

    /** Full price of a plan. */
    double price(int planId);

    /** Discounted price for re-customising a consumed/expired prefix. */
    double recustomizePrice(int planId);

    /** Whether a plan id exists in config. */
    boolean planExists(int planId);
}
