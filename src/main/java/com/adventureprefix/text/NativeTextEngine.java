package com.adventureprefix.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Self-built text engine (default). Supports:
 * <ul>
 *     <li>legacy codes: {@code &a} .. {@code &f}, {@code &0} .. {@code &9}, formats {@code &k-&o}, reset {@code &r}</li>
 *     <li>hex: {@code &#RRGGBB} and {@code #RRGGBB}</li>
 *     <li>RGB: {@code &{r,g,b}}</li>
 *     <li>gradient: {@code <gradient:#A:#B[:#C...]>text</gradient>} (per-character interpolation)</li>
 * </ul>
 * Applying any colour resets active decorations (legacy semantics).
 */
public final class NativeTextEngine implements TextEngine {

    @Override
    public String id() {
        return "native";
    }

    @Override
    public Component render(String raw) {
        if (raw == null || raw.isEmpty()) {
            return Component.empty();
        }
        Component result = Component.empty();
        StyleState state = new StyleState();
        StringBuilder buffer = new StringBuilder();

        int i = 0;
        int n = raw.length();
        while (i < n) {
            char c = raw.charAt(i);

            // gradient block
            if (c == '<') {
                int close = raw.indexOf('>', i);
                if (close > i) {
                    String tag = raw.substring(i + 1, close);
                    if (tag.toLowerCase().startsWith("gradient:")) {
                        int end = indexOfClose(raw, close + 1);
                        if (end >= 0) {
                            result = flush(result, buffer, state);
                            List<TextColor> colors = parseGradientColors(tag.substring("gradient:".length()));
                            String inner = raw.substring(close + 1, end);
                            result = result.append(renderGradient(inner, colors, state));
                            i = end + "</gradient>".length();
                            continue;
                        }
                    }
                }
            }

            if (c == '&' && i + 1 < n) {
                char next = raw.charAt(i + 1);
                // &#RRGGBB
                if (next == '#' && VisibleText.isHex(raw, i + 2, 6)) {
                    result = flush(result, buffer, state);
                    state.applyColor(TextColor.fromHexString("#" + raw.substring(i + 2, i + 8)));
                    i += 8;
                    continue;
                }
                // &{r,g,b}
                if (next == '{') {
                    int cl = raw.indexOf('}', i);
                    if (cl > i) {
                        TextColor rgb = parseRgb(raw.substring(i + 2, cl));
                        if (rgb != null) {
                            result = flush(result, buffer, state);
                            state.applyColor(rgb);
                            i = cl + 1;
                            continue;
                        }
                    }
                }
                // legacy code
                if (VisibleText.isLegacyCode(next)) {
                    result = flush(result, buffer, state);
                    applyLegacy(state, Character.toLowerCase(next));
                    i += 2;
                    continue;
                }
            }

            // standalone #RRGGBB
            if (c == '#' && VisibleText.isHex(raw, i + 1, 6)) {
                result = flush(result, buffer, state);
                state.applyColor(TextColor.fromHexString("#" + raw.substring(i + 1, i + 7)));
                i += 7;
                continue;
            }

            buffer.append(c);
            i++;
        }
        result = flush(result, buffer, state);
        return result;
    }

    private static int indexOfClose(String raw, int from) {
        return raw.toLowerCase().indexOf("</gradient>", from);
    }

    private Component renderGradient(String inner, List<TextColor> colors, StyleState outer) {
        if (colors.isEmpty()) {
            return new NativeTextEngine().render(inner);
        }
        // Parse inner decorations (ignore colour codes; gradient drives colour).
        StyleState deco = outer.copyDecorationsOnly();
        List<String> visible = new ArrayList<>();

        int i = 0;
        int n = inner.length();
        // Per visible char: collect the literal and the decoration style in effect.
        List<Style> decoStyles = new ArrayList<>();
        while (i < n) {
            char c = inner.charAt(i);
            if (c == '&' && i + 1 < n) {
                char next = inner.charAt(i + 1);
                if (next == '#' && VisibleText.isHex(inner, i + 2, 6)) { i += 8; continue; }
                if (next == '{') {
                    int cl = inner.indexOf('}', i);
                    if (cl > i) { i = cl + 1; continue; }
                }
                if (VisibleText.isLegacyCode(next)) {
                    applyLegacy(deco, Character.toLowerCase(next));
                    i += 2;
                    continue;
                }
            }
            if (c == '#' && VisibleText.isHex(inner, i + 1, 6)) { i += 7; continue; }
            // a visible char (handle surrogate pairs)
            int cp = inner.codePointAt(i);
            int len = Character.charCount(cp);
            visible.add(inner.substring(i, i + len));
            decoStyles.add(deco.toStyle());
            i += len;
        }

        int total = visible.size();
        Component out = Component.empty();
        for (int idx = 0; idx < total; idx++) {
            float t = total <= 1 ? 0f : (float) idx / (float) (total - 1);
            TextColor color = interpolate(colors, t);
            out = out.append(Component.text(visible.get(idx)).style(decoStyles.get(idx)).color(color));
        }
        return out;
    }

    static TextColor interpolate(List<TextColor> colors, float t) {
        if (colors.size() == 1) {
            return colors.get(0);
        }
        float scaled = t * (colors.size() - 1);
        int idx = (int) Math.floor(scaled);
        if (idx >= colors.size() - 1) {
            return colors.get(colors.size() - 1);
        }
        float local = scaled - idx;
        TextColor a = colors.get(idx);
        TextColor b = colors.get(idx + 1);
        int r = Math.round(a.red() + (b.red() - a.red()) * local);
        int g = Math.round(a.green() + (b.green() - a.green()) * local);
        int bl = Math.round(a.blue() + (b.blue() - a.blue()) * local);
        return TextColor.color(clamp(r), clamp(g), clamp(bl));
    }

    private static int clamp(int v) {
        return Math.max(0, Math.min(255, v));
    }

    private static List<TextColor> parseGradientColors(String spec) {
        List<TextColor> colors = new ArrayList<>();
        for (String part : spec.split(":")) {
            String p = part.trim();
            if (p.isEmpty()) {
                continue;
            }
            if (!p.startsWith("#")) {
                p = "#" + p;
            }
            TextColor color = TextColor.fromHexString(p);
            if (color != null) {
                colors.add(color);
            }
        }
        return colors;
    }

    private static TextColor parseRgb(String spec) {
        String[] parts = spec.split(",");
        if (parts.length != 3) {
            return null;
        }
        try {
            int r = clamp(Integer.parseInt(parts[0].trim()));
            int g = clamp(Integer.parseInt(parts[1].trim()));
            int b = clamp(Integer.parseInt(parts[2].trim()));
            return TextColor.color(r, g, b);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Component flush(Component result, StringBuilder buffer, StyleState state) {
        if (buffer.length() == 0) {
            return result;
        }
        Component piece = Component.text(buffer.toString()).style(state.toStyle());
        buffer.setLength(0);
        return result.append(piece);
    }

    private static void applyLegacy(StyleState state, char code) {
        switch (code) {
            case '0' -> state.applyColor(NamedTextColor.BLACK);
            case '1' -> state.applyColor(NamedTextColor.DARK_BLUE);
            case '2' -> state.applyColor(NamedTextColor.DARK_GREEN);
            case '3' -> state.applyColor(NamedTextColor.DARK_AQUA);
            case '4' -> state.applyColor(NamedTextColor.DARK_RED);
            case '5' -> state.applyColor(NamedTextColor.DARK_PURPLE);
            case '6' -> state.applyColor(NamedTextColor.GOLD);
            case '7' -> state.applyColor(NamedTextColor.GRAY);
            case '8' -> state.applyColor(NamedTextColor.DARK_GRAY);
            case '9' -> state.applyColor(NamedTextColor.BLUE);
            case 'a' -> state.applyColor(NamedTextColor.GREEN);
            case 'b' -> state.applyColor(NamedTextColor.AQUA);
            case 'c' -> state.applyColor(NamedTextColor.RED);
            case 'd' -> state.applyColor(NamedTextColor.LIGHT_PURPLE);
            case 'e' -> state.applyColor(NamedTextColor.YELLOW);
            case 'f' -> state.applyColor(NamedTextColor.WHITE);
            case 'k' -> state.applyDecoration(TextDecoration.OBFUSCATED);
            case 'l' -> state.applyDecoration(TextDecoration.BOLD);
            case 'm' -> state.applyDecoration(TextDecoration.STRIKETHROUGH);
            case 'n' -> state.applyDecoration(TextDecoration.UNDERLINED);
            case 'o' -> state.applyDecoration(TextDecoration.ITALIC);
            case 'r' -> state.reset();
            default -> {
            }
        }
    }

    /** Mutable rendering state. */
    private static final class StyleState {
        private TextColor color;
        private final Set<TextDecoration> decorations = EnumSet.noneOf(TextDecoration.class);

        void applyColor(TextColor c) {
            this.color = c;
            this.decorations.clear();
        }

        void applyDecoration(TextDecoration d) {
            this.decorations.add(d);
        }

        void reset() {
            this.color = null;
            this.decorations.clear();
        }

        StyleState copyDecorationsOnly() {
            StyleState s = new StyleState();
            s.decorations.addAll(this.decorations);
            return s;
        }

        Style toStyle() {
            Style.Builder b = Style.style();
            if (color != null) {
                b.color(color);
            }
            for (TextDecoration d : TextDecoration.values()) {
                b.decoration(d, decorations.contains(d));
            }
            return b.build();
        }
    }
}
