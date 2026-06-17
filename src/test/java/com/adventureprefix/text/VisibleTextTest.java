package com.adventureprefix.text;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class VisibleTextTest {

    @Test
    void stripsLegacyCodes() {
        assertEquals("Hi", VisibleText.stripMarkup("&aHi"));
    }

    @Test
    void stripsHexRgbAndGradient() {
        assertEquals("橙色文字", VisibleText.stripMarkup("&#FF8800橙色文字"));
        assertEquals("橙色文字", VisibleText.stripMarkup("#FF8800橙色文字"));
        assertEquals("橙色文字", VisibleText.stripMarkup("&{255,136,0}橙色文字"));
        assertEquals("ABC", VisibleText.stripMarkup("<gradient:#FF0000:#00FF00>ABC</gradient>"));
    }

    @Test
    void countsGraphemes() {
        assertEquals(2, VisibleText.countGraphemes("&aHi"));
        assertEquals(4, VisibleText.countGraphemes("&#FF8800国服第一"));
        assertEquals(3, VisibleText.countGraphemes("<gradient:#FF0000:#00FF00>ABC</gradient>"));
        assertEquals(4, VisibleText.countGraphemes("&l★王者★"));
    }

    @Test
    void countsEmojiAsOneGrapheme() {
        assertEquals(1, VisibleText.countGraphemes("👍"));
    }

    @Test
    void widthModeCountsCjkAsTwo() {
        assertEquals(6, VisibleText.countWidth("AB你好")); // 1 + 1 + 2 + 2
    }
}
