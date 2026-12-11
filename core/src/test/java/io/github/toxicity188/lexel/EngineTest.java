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
import io.github.toxicity188.lexel.exception.DictionaryCycleException;
import io.github.toxicity188.lexel.exception.TemplateParseException;
import io.github.toxicity188.lexel.exception.TemplateRenderException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class EngineTest {
    static String text(Component component) {
        return (component instanceof TextComponent t ? t.content() : "") +
            component.children().stream().map(EngineTest::text).collect(java.util.stream.Collectors.joining());
    }

    @Test
    void insertionAndCompilation() {
        var calls = new AtomicInteger();
        var engine = Lexel.<String>builder().registerPlaceholder("user", argument -> {
            calls.incrementAndGet();
            return (p, c) -> Component.text(p);
        }).create();
        var template = engine.parse("[Server] <gradient:red:blue>[user:n]</gradient> \\[user:n]");
        assertEquals(1, calls.get());
        assertEquals("[Server] <bold>x [user:n]", text(template.build("<bold>x")));
        assertEquals("[Server] y [user:n]", text(template.build("y")));
        var constant = engine.parse("<bold>hello");
        assertSame(constant.build("a"), constant.build("b"));
        assertThrows(TemplateParseException.class, () -> engine.parse("[unknown:x]"));
        assertThrows(TemplateParseException.class, () -> engine.parse("[context:x"));
        assertThrows(TemplateParseException.class, () -> engine.parse("<click:run_command:'[context:x]'>x"));
    }

    @Test
    void dictionarySnapshotsAndLocale() {
        var count = new AtomicInteger();
        var engine = Lexel.<Locale>builder().localeProvider(locale -> {
                count.incrementAndGet();
                return locale;
            })
            .dictionary(d -> d.put("a", "[dict:b][dict:b]").put("b",
                new ComponentDefinition("base", Map.of("ko", new LocalizedDefinition("ko"), "ko_kr", new LocalizedDefinition("kr")))))
            .create();
        var template = engine.parse("[dict:a]");
        assertEquals("krkr", text(template.build(Locale.KOREA)));
        assertEquals(1, count.get());
        assertEquals("koko", text(template.build(Locale.KOREAN)));
        assertEquals("basebase", text(template.build(Locale.US)));
        var next = engine.newBuilder().dictionary(d -> d.remove("b").put("b", "new")).create();
        assertEquals("newnew", text(next.parse("[dict:a]").build(Locale.US)));
        var loop = engine.newBuilder().dictionary(d -> d.remove("b").put("b", "[dict:a]")).create();
        assertTrue(assertThrows(DictionaryCycleException.class, () -> loop.parse("[dict:a]").build(Locale.US))
            .getMessage().contains("a -> b -> a"));
    }

    @Test
    void queryAndContextIsolation() {
        var engine = Lexel.<Integer>builder().registerQuery("health", (p, c) -> p)
            .registerQuery("unused", (p, c) -> {
                throw new AssertionError();
            }).create();
        var template = engine.parse("[molang:math.abs(q.health) + query.bonus]");
        var context = Context.builder().put("bonus", true).build();
        IntStream.range(0, 100).parallel().forEach(i ->
            assertEquals(String.valueOf(i + 1), text(template.build(-i, context))));
        assertEquals("3.5", text(template.build(100, context.toBuilder().put("health", -2.5).build())));
        assertThrows(TemplateRenderException.class, () -> template.build(1));
        assertThrows(ClassCastException.class, () -> context.get("bonus", String.class));
    }
}
