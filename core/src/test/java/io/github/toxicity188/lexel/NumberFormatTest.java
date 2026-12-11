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
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;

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
                .put("percentage", new ComponentDefinition("[molang:q.value|format=\"0%\"] [context:value]", null, "0.0000")))
            .create();
        var template = engine.parse(new ComponentDefinition(source, Map.of(
            "de", new LocalizedDefinition(source),
            "en-US", new LocalizedDefinition(source, "0.0%")
        ), "0.00"));
        var context = Context.builder().put("value", new BigDecimal("0.125")).build();
        assertEquals("0.125", text(engine.dictionary().get("plain").build(Locale.US, context)));
        assertEquals("0.12|12% 0.1250|0.12", text(template.build(Locale.ROOT, context)));
        try (var executor = Executors.newFixedThreadPool(8)) {
            var jobs = new ArrayList<Callable<String>>();
            for (int i = 0; i < 100; i++) {
                var locale = i % 2 == 0 ? Locale.GERMANY : Locale.US;
                jobs.add(() -> text(template.build(locale, context)));
            }
            var results = executor.invokeAll(jobs);
            for (int i = 0; i < results.size(); i++) {
                assertEquals(i % 2 == 0 ? "0,12|12% 0,1250|0,12" : "12.5%|12% 0.1250|12.5%", results.get(i).get());
            }
        }
    }

    @Test
    void defaultPatternIsSnapshottedAndCanBeDisabled() {
        var builder = Lexel.<String>builder();
        var first = builder.create();
        var disabled = builder.numberFormat(null).create();
        assertEquals("#,##0.##", Lexel.DEFAULT_NUMBER_FORMAT);
        assertEquals(Lexel.DEFAULT_NUMBER_FORMAT, first.numberFormat());
        assertNull(disabled.numberFormat());
        assertNull(disabled.newBuilder().create().numberFormat());

        var context = Context.builder().put("amount", new BigDecimal("1234.567")).build();
        assertEquals("1,234.57", text(first.parse("[context:amount]").build("player", context)));
        assertEquals("1234.567", text(disabled.parse("[context:amount]").build("player", context)));
        assertEquals("1,234.567",
            text(disabled.parse("[context:amount|format=\"#,##0.000\"]").build("player", context)));
    }

    @Test
    void inlineFormatsUseExactInputsAndDoNotChangeAdjacentPlaceholders() {
        var engine = Lexel.<String>builder()
            .registerNumericPlaceholder("custom", key -> (player, context) -> context.get(key, BigDecimal.class))
            .create();
        var context = Context.builder()
            .put("ratio", new BigDecimal("0.123456789123456789"))
            .put("total", new BigInteger("9007199254740993"))
            .build();
        var template = engine.parse("""
            [molang:0.1|format="0.000000000000"] [context:total|format="0"]
            [custom:ratio|format="0.0000000000000000%"] [context:ratio]
            [context:total|format="'[x]'0"]""");
        assertEquals("0.100000000000 9007199254740993\n12.3456789123456789% 0.12\n[x]9007199254740993",
            text(template.build("player", context)));
    }

    @Test
    void rejectsNonFiniteNumbersEvenWhenTheEngineDefaultIsDisabled() {
        var engine = Lexel.<String>builder().numberFormat(null)
            .registerNumericPlaceholder("custom", key -> (player, context) -> Float.NEGATIVE_INFINITY)
            .create();
        var context = Context.builder().put("n", Double.NaN).put("infinity", Double.POSITIVE_INFINITY).build();
        for (var source : new String[]{"[context:n]", "[context:infinity]", "[molang:q.infinity]", "[custom:x]"}) {
            assertThrows(TemplateRenderException.class, () -> engine.parse(source).build("player", context));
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
        assertThrows(TemplateParseException.class, () -> engine.parse("[context:x|format=\"0.0.0\"]"));
        assertThrows(TemplateParseException.class, () -> engine.parse("[context:x|format=0]"));
        var template = engine.parse("[context:x|format=\"0\"]");
        assertThrows(TemplateRenderException.class, () -> template.build("player", Context.builder().put("x", "3").build()));
    }
}
