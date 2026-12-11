/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.gaml;

import io.github.toxicity188.gaml.GamlBuilder;
import io.github.toxicity188.lexel.*;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.gson.LexelGson;
import com.google.gson.GsonBuilder;

import java.util.*;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class BindingTest {
    public record Messages<P>(Map<String, List<ComponentTemplate<P>>> groups) {}

    @Test
    void genericFields() {
        var engine = Lexel.<String>builder().create();
        var yaml = LexelGaml.registerTemplates(new GamlBuilder(), engine,
            new io.github.toxicity188.gaml.reflect.TypeToken<>() {
            }).create();
        var json = LexelGson.registerTemplates(new GsonBuilder(), engine,
            new com.google.gson.reflect.TypeToken<>() {
            }).create();
        var left = yaml.fromYaml("groups:\n  hi:\n    - value: '<bold>Hello'", new io.github.toxicity188.gaml.reflect.TypeToken<Messages<String>>() {
        });
        var right = json.fromJson("{\"groups\":{\"hi\":[\"<bold>Hello\"]}}", new com.google.gson.reflect.TypeToken<Messages<String>>() {
        });
        assertNull(yaml.fromYaml("null", new io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<String>>() {
        }));
        assertNull(json.fromJson("null", new com.google.gson.reflect.TypeToken<ComponentTemplate<String>>() {
        }));
        assertThrows(RuntimeException.class, () -> json.fromJson("\"hi\"", new com.google.gson.reflect.TypeToken<ComponentTemplate<Integer>>() {
        }));
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("hi", new io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<Integer>>() {
        }));
        assertNotNull(left);
        assertNotNull(right);
        assertEquals(left.groups().get("hi").getFirst().build("p"), right.groups().get("hi").getFirst().build("p"));
    }

    @Test
    void strictDefinitionFields() {
        var yaml = LexelGaml.registerDefinitions(new GamlBuilder()).create();
        var json = LexelGson.registerDefinitions(new GsonBuilder()).create();
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("value: false", ComponentDefinition.class));
        assertThrows(RuntimeException.class, () -> json.fromJson("{\"value\":false}", ComponentDefinition.class));
        assertNull(json.fromJson("null", ComponentDefinition.class));
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("value: a\nlangs: {}", ComponentDefinition.class));
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("value: a\nlang: text", ComponentDefinition.class));
        assertEquals(new ComponentDefinition("a"), yaml.fromYaml("value: a\nlang: null", ComponentDefinition.class));
        assertThrows(RuntimeException.class, () -> json.fromJson("{\"value\":\"a\",\"langs\":{}}", ComponentDefinition.class));
        var y = yaml.fromYaml("value: hello\nlang:\n  ko_kr:\n    value: hi", ComponentDefinition.class);
        var j = json.fromJson("{\"value\":\"hello\",\"lang\":{\"ko-KR\":{\"value\":\"hi\"}}}", ComponentDefinition.class);
        assertEquals(y, j);
    }

    @Test
    void numberFormatsBindAndRenderInBothFormats() {
        var engine = Lexel.<Locale>builder().localeProvider(locale -> locale).create();
        var yamlType = new io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<Locale>>() {};
        var jsonType = new com.google.gson.reflect.TypeToken<ComponentTemplate<Locale>>() {};
        var yaml = LexelGaml.registerTemplates(new GamlBuilder(), engine, yamlType).create();
        var json = LexelGson.registerTemplates(new GsonBuilder(), engine, jsonType).create();
        var yamlTemplate = yaml.fromYaml("""
            value: '[context:total]'
            number-format: '#,##0.00'
            lang:
              de:
                value: '[context:total]'
                number-format: '0.0%'
              en:
                value: '[context:total]'
                number-format: null
            """, yamlType);
        var jsonTemplate = json.fromJson("""
            {"value":"[context:total]","number-format":"#,##0.00","lang":{
              "de":{"value":"[context:total]","number-format":"0.0%"},
              "en":{"value":"[context:total]","number-format":null}
            }}
            """, jsonType);
        var context = io.github.toxicity188.lexel.context.Context.builder().put("total", 1234.5).build();
        for (var locale : List.of(Locale.US, Locale.GERMANY)) {
            var expected = locale.equals(Locale.US) ? "1,234.50" : "123450,0%";
            var result = net.kyori.adventure.text.Component.text(expected);
            assertEquals(result, yamlTemplate.build(locale, context));
            assertEquals(result, jsonTemplate.build(locale, context));
        }
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("value: hi\nnumber-format: 3", yamlType));
        assertThrows(RuntimeException.class, () -> json.fromJson("{\"value\":\"hi\",\"number-format\":3}", jsonType));
    }

    @Test
    void sourceDefinitionsRoundTripWithCanonicalFieldNames() {
        var source = new ComponentDefinition("[context:amount]", Map.of(
            "de_DE", new io.github.toxicity188.lexel.config.LocalizedDefinition("[context:amount]", "0.0%"),
            "en", new io.github.toxicity188.lexel.config.LocalizedDefinition("Amount: [context:amount]")
        ), "#,##0.00");
        var yaml = LexelGaml.registerDefinitions(new GamlBuilder().coerceScalars()).create();
        var json = LexelGson.registerDefinitions(new GsonBuilder().serializeNulls()).create();
        var yamlText = yaml.toYaml(source);
        var jsonText = json.toJson(source);
        assertTrue(yamlText.contains("number-format:"));
        assertTrue(jsonText.contains("\"number-format\":"));
        assertFalse(yamlText.contains("numberFormat"));
        assertFalse(jsonText.contains("numberFormat"));
        assertEquals(source, yaml.fromYaml(yamlText, ComponentDefinition.class));
        assertEquals(source, json.fromJson(jsonText, ComponentDefinition.class));

        var shorthand = new ComponentDefinition("hello");
        assertEquals(shorthand, yaml.fromYaml("hello", ComponentDefinition.class));
        assertEquals(shorthand, json.fromJson("\"hello\"", ComponentDefinition.class));
        assertEquals(shorthand, yaml.fromYaml("value: hello\nlang: null\nnumber-format: null", ComponentDefinition.class));
        assertEquals(shorthand, json.fromJson("""
            {"value":"hello","lang":null,"number-format":null}
            """, ComponentDefinition.class));
        for (var entry : List.of("value: true", "value: null", "number-format: '0'", "value: hi\nnumber-format: 3",
            "value: hi\nlang: invalid", "value: hi\nlang:\n  en: {number-format: '0'}",
            "value: hi\nlang:\n  en: null", "value: hi\nlang:\n  en: {value: hi, extra: 4}")) {
            assertThrows(RuntimeException.class, () -> yaml.fromYaml(entry, ComponentDefinition.class));
        }
        for (var entry : List.of("{\"value\":true}", "{\"value\":null}", "{\"value\":\"hi\",\"number-format\":3}",
            "{\"value\":\"hi\",\"lang\":{\"en\":null}}", "{\"value\":\"hi\",\"lang\":{\"en\":{\"value\":\"hi\",\"extra\":4}}}")) {
            assertThrows(RuntimeException.class, () -> json.fromJson(entry, ComponentDefinition.class));
        }
    }
}
