/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.lexel.exception.TemplateParseException;
import io.github.toxicity188.lexel.molang.QueryProvider;
import io.github.toxicity188.lexel.placeholder.NumericPlaceholderResolver;
import io.github.toxicity188.lexel.placeholder.PlaceholderResolver;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CompositionTest {
    @Test
    void registrationsAreAtomicAcrossNormalizedNamespaces() {
        PlaceholderResolver<String> text = key -> ComponentTemplate.constant(Component.text(key));
        NumericPlaceholderResolver<String> number = key -> (player, context) -> 2;
        QueryProvider<String> query = (player, context) -> 3;
        var builder = Lexel.<String>builder()
            .registerPlaceholder("used", text)
            .registerNumericPlaceholder("amount", number)
            .registerQuery("score", query);
        var before = builder.create();

        assertThrows(IllegalArgumentException.class, () -> builder.registerPlaceholders(Map.of("x", text, "X", text)));
        assertThrows(IllegalArgumentException.class, () -> builder.registerPlaceholders(Map.of("x", text, "DICT", text)));
        assertThrows(IllegalArgumentException.class, () -> builder.registerPlaceholders(Map.of("x", text, "AMOUNT", text)));
        assertThrows(IllegalArgumentException.class, () -> builder.registerNumericPlaceholders(Map.of("n", number, "USED", number)));
        assertThrows(IllegalArgumentException.class, () -> builder.registerNumericPlaceholders(Map.of("n", number, "N", number)));
        assertThrows(IllegalArgumentException.class, () -> builder.registerQueries(Map.of("x", query, "X", query)));
        assertThrows(IllegalArgumentException.class, () -> builder.registerQueries(Map.of("x", query, "bad-key", query)));
        assertThrows(
            IllegalArgumentException.class,
            () -> builder.registerAll(Map.of("x", text), Map.of("X", number), Map.of("x", query))
        );
        assertThrows(
            IllegalArgumentException.class,
            () -> builder.registerAll(Map.of("x", text), Map.of("n", number), Map.of("SCORE", query))
        );

        var providers = new LinkedHashMap<String, QueryProvider<String>>();
        providers.put("x", query);
        providers.put("null", null);
        assertThrows(NullPointerException.class, () -> builder.registerQueries(providers));
        providers.remove("null");
        assertSame(builder, builder.registerQueries(providers));
        providers.clear();
        var engine = builder.registerPlaceholders(Map.of("X", text))
            .registerNumericPlaceholders(Map.of("N", number))
            .dictionary(Map.of("result", new ComponentDefinition("[x:a][n:][molang:q.x]")))
            .create();
        assertThrows(TemplateParseException.class, () -> before.parse("[x:a]"));
        assertEquals(Component.text("a23"), engine.newBuilder().create().parse("[dict:result]").build("p").compact());
        assertThrows(IllegalArgumentException.class, () -> engine.newBuilder().registerQuery("X", query));
    }

    @Test
    void contextsCompareByValueAndOverlayWithoutMutatingInputs() {
        var entries = new LinkedHashMap<String, Integer>();
        entries.put("count", 1);
        var first = Context.of(entries);
        var builder = Context.builder().putAll(entries);
        entries.clear();
        assertEquals(Context.of("count", 1), first);
        assertEquals(first.hashCode(), builder.build().hashCode());
        var overlay = Context.of("count", 2).with("Count", 3);
        var merged = first.merge(overlay);
        assertEquals(overlay, merged);
        assertEquals(merged, Context.of("Count", 3).merge(Context.of("count", 2)));
        assertEquals(2, merged.size());
        assertEquals(merged, builder.putAll(overlay).build());
        assertEquals(first.with("count", 2), merged.without("Count"));
        assertEquals(1, first.get("count"));
        assertTrue(first.without("count").isEmpty());
        entries.put("later", 4);
        entries.put("invalid", null);
        assertThrows(NullPointerException.class, () -> builder.putAll(entries));
        assertThrows(NullPointerException.class, () -> Context.of(entries));
        assertEquals(merged, builder.build());
    }

    @Test
    void compositionIsLazyOrderedAndCompactsOnlyOnRequest() {
        var calls = new ArrayList<String>();
        var fixed = Component.text("<red>");
        var start = ComponentTemplate.<String>constant(fixed);
        assertSame(fixed, start.build("p"));
        var template = start.map(component -> {
            calls.add("map");
            return component;
        }).append((player, context) -> {
            calls.add(player);
            return Component.text(String.valueOf(context.get("count")));
        }).append(Component.text("!"));
        assertTrue(calls.isEmpty());
        var context = Context.of("count", 1);
        assertEquals(fixed.append(Component.text(1)).append(Component.text("!")), template.build("a", context));
        assertEquals(Component.text("<red>2!"), template.compact().build("b", context.with("count", 2)));
        assertEquals(List.of("map", "a", "map", "b"), calls);
    }
}
