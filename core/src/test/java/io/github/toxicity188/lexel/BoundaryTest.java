/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.lexel.exception.DictionaryCycleException;
import io.github.toxicity188.lexel.exception.TemplateParseException;
import io.github.toxicity188.lexel.exception.TemplateRenderException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BoundaryTest {
    @Test
    void argumentBoundaries() {
        var engine = Lexel.<String>builder().registerPlaceholder("raw", a -> (p, c) -> Component.text(a)).create();
        for (var argument : java.util.List.of("q.x[0]:y", "'x]y'", "'x\\'y':z", "a?b:c")) {
            assertEquals(Component.text(argument), engine.parse("[RAW:" + argument + "]").build("p").compact());
        }
        assertEquals(Component.text("a]z"), engine.parse("[raw:a\\]z]").build("p").compact());
        for (var source : java.util.List.of("<lang:chat.type.text>", "<hover:show_text:'hello'>x", "<click:run_command:'/x'>x"))
            assertEquals(MiniMessage.miniMessage().deserialize(source), engine.parse(source).build("p"));
    }

    @Test
    void boundedDictionaryDepth() {
        var engine = Lexel.<String>builder().dictionary(d -> {
            for (int i = 0; i < 65; i++) d.put("" + i, "[dict:" + (i + 1) + "]");
            d.put("65", "end");
            d.put("self", "[dict:self]");
        }).create();
        assertThrows(TemplateRenderException.class, () -> engine.parse("[dict:0]").build("p"));
        assertThrows(DictionaryCycleException.class, () -> engine.parse("[dict:self]").build("p"));
    }

    @Test
    void molangFailuresAndIsolation() {
        var engine = Lexel.<Integer>builder().registerQuery("huge", (p, c) -> Double.POSITIVE_INFINITY).create();
        assertThrows(TemplateParseException.class, () -> engine.parse("[molang:1 + ]"));
        assertThrows(TemplateRenderException.class, () -> engine.parse("[molang:q.huge]").build(0));
        assertThrows(TemplateRenderException.class, () -> engine.parse("[molang:loop(100000, {v.x = 1;}); return v.x;]").build(0));
        var template = engine.parse("[molang:v.i = v.i + 1; return v.i;]");
        assertEquals(Component.text("1"), template.build(1).compact());
        assertEquals(Component.text("1"), template.build(2).compact());
        var values = Context.builder().put("i", 1);
        var snapshot = values.build();
        values.put("i", 2);
        assertEquals(1, snapshot.get("i"));
        assertThrows(UnsupportedOperationException.class, () -> snapshot.values().clear());
    }
}
