package com.adventureprefix.text;

import com.adventureprefix.config.PluginConfig;

import java.util.Locale;

/** Validates a custom prefix template against the configured length and content rules. */
public final class PrefixValidator {

    public enum Result {
        OK,
        TOO_SHORT,
        TOO_LONG,
        ILLEGAL,
        PROFANITY
    }

    private final PluginConfig config;

    public PrefixValidator(PluginConfig config) {
        this.config = config;
    }

    public int count(String template) {
        return config.widthMode()
                ? VisibleText.countWidth(template)
                : VisibleText.countGraphemes(template);
    }

    public Result validate(String template) {
        String visible = VisibleText.stripMarkup(template);
        if (isIllegal(visible)) {
            return Result.ILLEGAL;
        }
        int count = count(template);
        if (count < config.lengthMin()) {
            return Result.TOO_SHORT;
        }
        if (count > config.lengthMax()) {
            return Result.TOO_LONG;
        }
        if (config.profanityFilter() && hasProfanity(visible)) {
            return Result.PROFANITY;
        }
        return Result.OK;
    }

    private boolean isIllegal(String visible) {
        if (visible.isBlank()) {
            return true;
        }
        if (!visible.equals(visible.strip())) {
            return true; // leading/trailing whitespace
        }
        for (int i = 0; i < visible.length(); i++) {
            char c = visible.charAt(i);
            if (c == '\n' || c == '\r' || c == '\t') {
                return true;
            }
            // zero-width / invisible formatting characters
            if (c == '\u200B' || c == '\u200C' || c == '\u200D' || c == '\uFEFF' || c == '\u00A0') {
                return true;
            }
        }
        return false;
    }

    private boolean hasProfanity(String visible) {
        String lower = visible.toLowerCase(Locale.ROOT);
        for (String word : config.profanityWords()) {
            if (!word.isBlank() && lower.contains(word.toLowerCase(Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }
}
