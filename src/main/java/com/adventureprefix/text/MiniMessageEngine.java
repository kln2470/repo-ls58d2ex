package com.adventureprefix.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

/**
 * Backup engine. Not used by default; enabled only when {@code engine: minimessage} is configured.
 * Delegates parsing to Adventure's MiniMessage (which natively supports gradients, hex, etc.).
 */
public final class MiniMessageEngine implements TextEngine {

    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    @Override
    public String id() {
        return "minimessage";
    }

    @Override
    public Component render(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        return miniMessage.deserialize(raw);
    }
}
