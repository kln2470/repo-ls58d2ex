package com.adventureprefix.text;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.List;

/**
 * Utilities for computing the "visible" content of a template, ignoring all colour and
 * formatting markup. Used for length validation of custom prefixes and for gradient
 * character distribution.
 *
 * <p>Markup ignored (not counted): {@code &x} legacy codes, {@code &#RRGGBB}, {@code #RRGGBB},
 * {@code &{r,g,b}}, and {@code <gradient:...>} / {@code </gradient>} tags.</p>
 */
public final class VisibleText {

    private VisibleText() {
    }

    /** Strip all colour/format markup, returning only the characters that are actually displayed. */
    public static String stripMarkup(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        StringBuilder out = new StringBuilder(raw.length());
        int i = 0;
        int n = raw.length();
        while (i < n) {
            char c = raw.charAt(i);

            // <gradient:...> or </gradient>
            if (c == '<') {
                int close = raw.indexOf('>', i);
                if (close > i) {
                    String tag = raw.substring(i + 1, close).toLowerCase();
                    if (tag.startsWith("gradient") || tag.equals("/gradient")) {
                        i = close + 1;
                        continue;
                    }
                }
            }

            if (c == '&' && i + 1 < n) {
                char next = raw.charAt(i + 1);
                // &#RRGGBB
                if (next == '#' && i + 8 <= n && isHex(raw, i + 2, 6)) {
                    i += 8;
                    continue;
                }
                // &{r,g,b}
                if (next == '{') {
                    int close = raw.indexOf('}', i);
                    if (close > i) {
                        i = close + 1;
                        continue;
                    }
                }
                // &x legacy code
                if (isLegacyCode(next)) {
                    i += 2;
                    continue;
                }
            }

            // standalone #RRGGBB
            if (c == '#' && i + 7 <= n && isHex(raw, i + 1, 6)) {
                i += 7;
                continue;
            }

            out.append(c);
            i++;
        }
        return out.toString();
    }

    /** Count visible characters using grapheme clusters (each emoji/CJK char counts as 1). */
    public static int countGraphemes(String raw) {
        String visible = stripMarkup(raw);
        if (visible.isEmpty()) {
            return 0;
        }
        BreakIterator it = BreakIterator.getCharacterInstance();
        it.setText(visible);
        int count = 0;
        int start = it.first();
        for (int end = it.next(); end != BreakIterator.DONE; start = end, end = it.next()) {
            count++;
        }
        return count;
    }

    /** Count visible characters using display width: CJK/fullwidth/emoji = 2, otherwise 1. */
    public static int countWidth(String raw) {
        String visible = stripMarkup(raw);
        int width = 0;
        int i = 0;
        while (i < visible.length()) {
            int cp = visible.codePointAt(i);
            width += isWide(cp) ? 2 : 1;
            i += Character.charCount(cp);
        }
        return width;
    }

    /** Split the visible content into individual grapheme clusters (for gradient colouring). */
    public static List<String> graphemes(String visible) {
        List<String> list = new ArrayList<>();
        if (visible.isEmpty()) {
            return list;
        }
        BreakIterator it = BreakIterator.getCharacterInstance();
        it.setText(visible);
        int start = it.first();
        for (int end = it.next(); end != BreakIterator.DONE; start = end, end = it.next()) {
            list.add(visible.substring(start, end));
        }
        return list;
    }

    static boolean isHex(String s, int from, int len) {
        if (from + len > s.length()) {
            return false;
        }
        for (int i = from; i < from + len; i++) {
            char c = Character.toLowerCase(s.charAt(i));
            boolean ok = (c >= '0' && c <= '9') || (c >= 'a' && c <= 'f');
            if (!ok) {
                return false;
            }
        }
        return true;
    }

    static boolean isLegacyCode(char c) {
        char l = Character.toLowerCase(c);
        return (l >= '0' && l <= '9') || (l >= 'a' && l <= 'f')
                || (l >= 'k' && l <= 'o') || l == 'r';
    }

    private static boolean isWide(int cp) {
        if (cp >= 0x1100 && cp <= 0x115F) return true;      // Hangul Jamo
        if (cp >= 0x2E80 && cp <= 0xA4CF) return true;      // CJK & radicals
        if (cp >= 0xAC00 && cp <= 0xD7A3) return true;      // Hangul Syllables
        if (cp >= 0xF900 && cp <= 0xFAFF) return true;      // CJK Compatibility Ideographs
        if (cp >= 0xFE30 && cp <= 0xFE4F) return true;      // CJK Compatibility Forms
        if (cp >= 0xFF00 && cp <= 0xFF60) return true;      // Fullwidth Forms
        if (cp >= 0xFFE0 && cp <= 0xFFE6) return true;      // Fullwidth signs
        if (cp >= 0x1F300 && cp <= 0x1FAFF) return true;    // Emoji & symbols
        if (cp >= 0x20000 && cp <= 0x3FFFD) return true;    // CJK Extension B+
        return false;
    }
}
