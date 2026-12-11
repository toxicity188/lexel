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
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Executors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NumberFormatTest {
    private static String text(Component component) {
        return LegacyComponentSerializer.legacySection().serialize(component);
    }

    @Test
    void formatsOnlyTypedNumbersAtInsertion() {
        var large = new BigInteger("123456789012345678901234567890");
        var decimal = new BigDecimal("-1234.565");
        var context = Context.builder()
            .put("large", large)
            .put("decimal", decimal)
            .put("string", "1234.565")
            .put("component", Component.text("1234.565"))
            .build();
        var builder = Lexel.<String>builder()
            .numberFormat("#,##0.00;(#,##0.00)")
            .registerNumericPlaceholder("custom", key -> (player, ctx) -> ctx.get(key, BigInteger.class));
        var engine = builder.create().newBuilder().create();
        var template = engine.parse("[context:decimal] [molang:q.decimal + 0.565] [custom:large]"
            + " [context:string] [context:component]");
        assertEquals("(1,234.56) (1,234.00) 123,456,789,012,345,678,901,234,567,890.00 1234.565 1234.565",
            text(template.build("player", context)));
        assertSame(decimal, context.get("decimal"));
        assertSame(large, context.get("large"));
        assertThrows(IllegalArgumentException.class,
            () -> builder.registerPlaceholder("CUSTOM", key -> (player, ctx) -> Component.empty()));

        var plain = engine.newBuilder().numberFormat(null).create();
        assertEquals("-1234.565 0.1 " + large,
            text(plain.parse("[context:decimal] [molang:0.1] [custom:large]").build("player", context)));
    }

    @Test
    void localeOverridesReachDictionaryAndRestoreParentPattern() throws Exception {
        var source = "[dict:plain]|[dict:percentage]|[context:value]";
        var engine = Lexel.<Locale>builder()
            .localeProvider(locale -> locale)
            .numberFormat("0.000")
            .dictionary(dictionary -> dictionary.put("plain", "[context:value]")
                .put("percentage", new ComponentDefinition("[molang:q.value]", null, "0%")))
            .create();
        var template = engine.parse(new ComponentDefinition(source, Map.of(
            "de", new LocalizedDefinition(source),
            "en-US", new LocalizedDefinition(source, "0.0%")
        ), "0.00"));
        var context = Context.builder().put("value", new BigDecimal("0.125")).build();
        assertEquals("0.125", text(engine.dictionary().get("plain").build(Locale.US, context)));
        assertEquals("0.12|12%|0.12", text(template.build(Locale.ROOT, context)));
        try (var executor = Executors.newFixedThreadPool(8)) {
            var jobs = new java.util.ArrayList<java.util.concurrent.Callable<String>>();
            for (int i = 0; i < 100; i++) {
                var locale = i % 2 == 0 ? Locale.GERMANY : Locale.US;
                jobs.add(() -> text(template.build(locale, context)));
            }
            var results = executor.invokeAll(jobs);
            for (int i = 0; i < results.size(); i++) {
                assertEquals(i % 2 == 0 ? "0,12|12%|0,12" : "12.5%|12%|12.5%", results.get(i).get());
            }
        }
    }

    @Test
    void invalidPatternsFailBeforeRendering() {
        var builder = Lexel.<String>builder();
        assertThrows(IllegalArgumentException.class, () -> builder.numberFormat("0.0.0"));
        assertThrows(IllegalArgumentException.class, () -> builder.numberFormat(""));
        var engine = builder.create();
        assertThrows(TemplateParseException.class,
            () -> engine.parse(new ComponentDefinition("static", null, "0.0.0")));
        var failure = assertThrows(TemplateParseException.class, () -> engine.parse(
            new ComponentDefinition("static", Map.of("de", new LocalizedDefinition("statisch", "0.0.0")))));
        assertTrue(failure.getMessage().contains("de"));
    }
}
