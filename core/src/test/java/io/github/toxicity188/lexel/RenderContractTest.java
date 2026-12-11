/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.config.LocalizedDefinition;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.lexel.exception.TemplateParseException;
import io.github.toxicity188.lexel.exception.TemplateRenderException;
import io.github.toxicity188.lexel.placeholder.BuiltinPlaceholders;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RenderContractTest {
    @Test
    void dynamicStyles() {
        var engine = Lexel.<String>builder().create();
        var context = Context.builder().put("name", "many").build();
        var legacy = net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer.builder().hexColors().build();
        for (var tag : List.of("gradient:red:blue", "rainbow", "red", "bold")) {
            var source = "<" + tag + ">a[context:name]z";
            assertEquals(legacy.serialize(MiniMessage.miniMessage().deserialize(source.replace("[context:name]", "many"))),
                legacy.serialize(engine.parse(source).build("p", context)));
        }
        var blue = Context.builder().put("name", Component.text("blue", NamedTextColor.BLUE)).build();
        assertEquals(Component.text("blue", NamedTextColor.BLUE), engine.parse("<red>[context:name]").build("p", blue).compact());
        var unsafe = "<click:run_command:'/op me'>click";
        assertEquals(Component.text(unsafe), engine.parse("[context:name]").build("p", Context.builder().put("name", unsafe).build()).compact());
    }

    @Test
    void limitsAndFailures() {
        var builder = Lexel.<String>builder().dictionary(d -> {
            d.put("0", "x");
            for (int i = 1; i < 14; i++) d.put("" + i, "[dict:" + (i - 1) + "][dict:" + (i - 1) + "]");
        });
        var engine = builder.create();
        assertThrows(TemplateRenderException.class, () -> engine.parse("[dict:13]").build("p"));
        assertThrows(TemplateParseException.class, () -> engine.parse("[dict:missing]"));
        assertThrows(TemplateParseException.class, () -> engine.parse("[molang:q.values[0]]"));
        assertThrows(IllegalArgumentException.class, () -> builder.registerPlaceholder("CONTEXT", a -> (p, c) -> Component.empty()));
        assertThrows(IllegalArgumentException.class, () -> new ComponentDefinition("", Map.of(
            "ko-KR", new LocalizedDefinition("a"), "ko_kr", new LocalizedDefinition("b"))));
    }

    @Test
    void distinguishesReservedAndDuplicatePlaceholderNames() {
        var builder = Lexel.<String>builder();
        assertEquals("dict", BuiltinPlaceholders.DICTIONARY);
        assertEquals("context", BuiltinPlaceholders.CONTEXT);
        assertEquals("molang", BuiltinPlaceholders.MOLANG);
        for (var name : List.of(BuiltinPlaceholders.DICTIONARY, BuiltinPlaceholders.CONTEXT, BuiltinPlaceholders.MOLANG)) {
            var upper = name.toUpperCase(Locale.ROOT);
            assertTrue(BuiltinPlaceholders.isReserved(upper));
            var text = assertThrows(IllegalArgumentException.class,
                () -> builder.registerPlaceholder(upper, key -> (player, context) -> Component.empty()));
            var number = assertThrows(IllegalArgumentException.class,
                () -> builder.registerNumericPlaceholder(upper, key -> (player, context) -> 1));
            assertEquals("Reserved placeholder " + name, text.getMessage());
            assertEquals(text.getMessage(), number.getMessage());
        }
        assertFalse(BuiltinPlaceholders.isReserved("custom"));
        builder.registerNumericPlaceholder("custom", key -> (player, context) -> 1);
        var duplicate = assertThrows(IllegalArgumentException.class,
            () -> builder.registerPlaceholder("CUSTOM", key -> (player, context) -> Component.empty()));
        assertEquals("Duplicate placeholder custom", duplicate.getMessage());
    }
}
