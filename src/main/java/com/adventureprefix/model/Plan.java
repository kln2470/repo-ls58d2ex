package com.adventureprefix.model;

import java.time.Period;

/**
 * A purchasable plan, fully defined in config (non-hardcoded).
 *
 * @param id       plan id (1..4 by default, but any id is allowed)
 * @param type     personal or team
 * @param duration entitlement length once activated (e.g. P3M / P1Y)
 * @param size     number of eligible players (owner included); 1 for personal, 5 for team by default
 * @param price    full price (used by the payment integration)
 * @param edits    number of additional changes allowed after the first set (0 = locked)
 */
public record Plan(int id, PlanType type, Period duration, int size, double price, int edits) {
}
