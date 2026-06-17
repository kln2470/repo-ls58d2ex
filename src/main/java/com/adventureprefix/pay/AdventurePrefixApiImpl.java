package com.adventureprefix.pay;

import com.adventureprefix.config.ConfigManager;
import com.adventureprefix.entitlement.EntitlementService;
import com.adventureprefix.model.Plan;
import org.bukkit.Bukkit;

import java.util.UUID;

public final class AdventurePrefixApiImpl implements AdventurePrefixApi {

    private final EntitlementService entitlements;
    private final ConfigManager config;

    public AdventurePrefixApiImpl(EntitlementService entitlements, ConfigManager config) {
        this.entitlements = entitlements;
        this.config = config;
    }

    @Override
    public boolean grant(UUID owner, int planId, boolean renew) {
        boolean ok = entitlements.grant(owner, planId, renew);
        if (ok) {
            Bukkit.getPluginManager().callEvent(new PrefixGrantEvent(owner, planId, renew));
        }
        return ok;
    }

    @Override
    public void revoke(UUID owner) {
        entitlements.revoke(owner);
    }

    @Override
    public boolean isEligible(UUID player) {
        return entitlements.isEligible(player);
    }

    @Override
    public double price(int planId) {
        Plan plan = config.config().plan(planId);
        return plan == null ? -1 : plan.price();
    }

    @Override
    public double recustomizePrice(int planId) {
        Plan plan = config.config().plan(planId);
        return plan == null ? -1 : plan.price() * config.config().recustomizeDiscount();
    }

    @Override
    public boolean planExists(int planId) {
        return config.config().plan(planId) != null;
    }
}
