package com.adventureprefix.text;

import com.adventureprefix.config.PluginConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PrefixValidatorTest {

    private final PrefixValidator validator = new PrefixValidator(new PluginConfig());

    @Test
    void acceptsNormalPrefix() {
        assertEquals(PrefixValidator.Result.OK, validator.validate("&aHi"));
        assertEquals(PrefixValidator.Result.OK, validator.validate("&#FF8800国服第一"));
    }

    @Test
    void rejectsTooLong() {
        assertEquals(PrefixValidator.Result.TOO_LONG, validator.validate("ABCDEFGHIJKLM")); // 13 chars
    }

    @Test
    void rejectsBlankAndWhitespaceEdges() {
        assertEquals(PrefixValidator.Result.ILLEGAL, validator.validate("&a   "));
        assertEquals(PrefixValidator.Result.ILLEGAL, validator.validate(" x"));
        assertEquals(PrefixValidator.Result.ILLEGAL, validator.validate("x "));
    }

    @Test
    void rejectsNewlineAndZeroWidth() {
        assertEquals(PrefixValidator.Result.ILLEGAL, validator.validate("a\nb"));
        assertEquals(PrefixValidator.Result.ILLEGAL, validator.validate("a\u200Bb"));
    }
}
