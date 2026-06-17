package com.adventureprefix.text;

import com.adventureprefix.papi.PapiResolver;
import net.kyori.adventure.text.Component;
import org.bukkit.OfflinePlayer;

/** Central rendering facade: PAPI resolution followed by the active text engine. Engine is switchable. */
public final class TextService {

    private TextEngine engine;
    private final PapiResolver papi;

    public TextService(TextEngine engine, PapiResolver papi) {
        this.engine = engine;
        this.papi = papi;
    }

    public TextEngine engine() {
        return engine;
    }

    public void engine(TextEngine engine) {
        this.engine = engine;
    }

    /** Render without PAPI resolution. */
    public Component render(String raw) {
        return engine.render(raw == null ? "" : raw);
    }

    /** Resolve PAPI placeholders for the player, then render. */
    public Component render(OfflinePlayer player, String raw) {
        return engine.render(papi.resolve(player, raw == null ? "" : raw));
    }
}
