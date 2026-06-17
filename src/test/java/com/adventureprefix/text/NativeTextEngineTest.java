package com.adventureprefix.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NativeTextEngineTest {

    private final NativeTextEngine engine = new NativeTextEngine();

    private static String plain(Component c) {
        return PlainTextComponentSerializer.plainText().serialize(c);
    }

    private static List<TextComponent> leaves(Component c) {
        List<TextComponent> out = new ArrayList<>();
        collect(c, out);
        return out;
    }

    private static void collect(Component c, List<TextComponent> out) {
        if (c instanceof TextComponent tc && !tc.content().isEmpty()) {
            out.add(tc);
        }
        for (Component child : c.children()) {
            collect(child, out);
        }
    }

    @Test
    void legacyColourAppliesAndStrips() {
        Component c = engine.render("&aHi");
        assertEquals("Hi", plain(c));
        assertEquals(NamedTextColor.GREEN, leaves(c).get(0).color());
    }

    @Test
    void boldDecorationApplies() {
        Component c = engine.render("&lBold");
        assertEquals("Bold", plain(c));
        assertEquals(TextDecoration.State.TRUE,
                leaves(c).get(0).decoration(TextDecoration.BOLD));
    }

    @Test
    void hexWithAmpersand() {
        Component c = engine.render("&#FF8800X");
        assertEquals("X", plain(c));
        assertEquals(TextColor.fromHexString("#FF8800"), leaves(c).get(0).color());
    }

    @Test
    void standaloneHex() {
        Component c = engine.render("#FF8800X");
        assertEquals(TextColor.fromHexString("#FF8800"), leaves(c).get(0).color());
    }

    @Test
    void rgbSyntaxEqualsHex() {
        Component c = engine.render("&{255,136,0}X");
        assertEquals(TextColor.fromHexString("#FF8800"), leaves(c).get(0).color());
    }

    @Test
    void gradientInterpolatesPerCharacter() {
        Component c = engine.render("<gradient:#FF0000:#00FF00>ABC</gradient>");
        assertEquals("ABC", plain(c));
        List<TextComponent> leaves = leaves(c);
        assertEquals(3, leaves.size());
        assertEquals(TextColor.color(255, 0, 0), leaves.get(0).color());
        assertEquals(TextColor.color(0, 255, 0), leaves.get(2).color());
        // middle char is interpolated, not equal to either endpoint
        assertNotEquals(leaves.get(0).color(), leaves.get(1).color());
        assertNotEquals(leaves.get(2).color(), leaves.get(1).color());
    }

    @Test
    void gradientKeepsDecorations() {
        Component c = engine.render("<gradient:#FF0000:#0000FF>&lAB</gradient>");
        for (TextComponent leaf : leaves(c)) {
            assertEquals(TextDecoration.State.TRUE, leaf.decoration(TextDecoration.BOLD));
        }
    }

    @Test
    void emptyInputYieldsEmpty() {
        assertEquals("", plain(engine.render("")));
        assertTrue(leaves(engine.render("")).isEmpty());
    }
}
