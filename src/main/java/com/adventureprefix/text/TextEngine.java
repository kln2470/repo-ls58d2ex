package com.adventureprefix.text;

import net.kyori.adventure.text.Component;

/**
 * Renders a raw template string into an Adventure {@link Component}.
 * Implementations are interchangeable (native self-built engine or MiniMessage fallback).
 */
public interface TextEngine {

    /** Render a raw template (may contain &amp; codes, hex, RGB and gradient tags) into a component. */
    Component render(String raw);

    /** Identifier of this engine, e.g. {@code native} or {@code minimessage}. */
    String id();
}
