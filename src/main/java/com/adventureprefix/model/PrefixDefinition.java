package com.adventureprefix.model;

/**
 * A permission-based group prefix definition (from prefixes.yml).
 *
 * @param id         unique id
 * @param weight     higher weight wins when a player matches multiple
 * @param permission permission node granting this prefix
 * @param format     prefix template (supports colour markup and PAPI placeholders)
 */
public record PrefixDefinition(String id, int weight, String permission, String format) {
}
