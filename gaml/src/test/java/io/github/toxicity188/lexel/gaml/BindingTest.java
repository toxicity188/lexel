/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.gaml;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import io.github.toxicity188.gaml.GamlBuilder;
import io.github.toxicity188.gaml.adapter.YamlDeserializer;
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.lexel.gson.LexelGson;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class BindingTest {
    public record Messages<P>(Map<String, List<ComponentTemplate<P>>> groups) {}

    @Test
    void directTemplateRegistrationUsesExistingHierarchyAdapters() {
        var engine = Lexel.<String>builder().create();
        var yamlType = new io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<String>>() {};
        var jsonType = new com.google.gson.reflect.TypeToken<ComponentTemplate<String>>() {};
        var definition = new ComponentDefinition("[context:name]");
        YamlDeserializer<ComponentDefinition> yamlAdapter = (node, type, context) -> definition;
        JsonDeserializer<ComponentDefinition> jsonAdapter = (node, type, context) -> definition;
        var yaml = new GamlBuilder()
            .registerTypeHierarchyAdapter(ComponentDefinition.class, yamlAdapter)
            .registerDeserializer(yamlType, LexelGaml.templateDeserializer(engine))
            .create();
        var json = new GsonBuilder()
            .registerTypeHierarchyAdapter(ComponentDefinition.class, jsonAdapter)
            .registerTypeAdapter(jsonType.getType(), LexelGson.templateDeserializer(engine))
            .create();
        var left = yaml.fromYaml("custom: true", yamlType);
        var right = json.fromJson("{\"custom\":true}", jsonType);
        var context = Context.of("name", "Kai");
        assertNotNull(left);
        assertEquals(Component.text("Kai"), left.build("p", context).compact());
        assertEquals(Component.text("Kai"), right.build("p", context).compact());
    }

    @Test
    void hostRejectionsDoNotFallBackToShorthand() {
        var engine = Lexel.<String>builder().create();
        var yamlType = new io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<String>>() {};
        var jsonType = new com.google.gson.reflect.TypeToken<ComponentTemplate<String>>() {};
        var rejected = new IllegalArgumentException("Rejected by host");
        JsonDeserializer<ComponentDefinition> reject = (node, type, context) -> {
            throw rejected;
        };
        var yaml = LexelGaml.registerDefinitions(new GamlBuilder())
            .registerDeserializer(ComponentDefinition.class, (node, type, context) -> {
                throw rejected;
            });
        var json = LexelGson.registerDefinitions(new GsonBuilder())
            .registerTypeAdapter(ComponentDefinition.class, reject);
        var yamlBinder = LexelGaml.registerTemplates(yaml, engine, yamlType).create();
        var jsonBinder = LexelGson.registerTemplates(json, engine, jsonType).create();
        var failure = assertThrows(RuntimeException.class, () -> yamlBinder.fromYaml("hello", yamlType));
        while (failure.getCause() instanceof RuntimeException cause) {
            failure = cause;
        }
        assertSame(rejected, failure);
        var jsonFailure = assertThrows(IllegalArgumentException.class, () -> jsonBinder.fromJson("\"hello\"", jsonType));
        assertSame(rejected, jsonFailure);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void nestedTemplatesUseHostDefinitions(boolean hostFirst) {
        var engine = Lexel.<String>builder().dictionary(d -> d.put("key", "host")).create();
        var yaml = new GamlBuilder();
        var json = new GsonBuilder();
        YamlDeserializer<ComponentDefinition> yamlAdapter = (node, type, context) -> {
            assertEquals(ComponentDefinition.class, type);
            return new ComponentDefinition("[dict:key]");
        };
        JsonDeserializer<ComponentDefinition> jsonAdapter = (node, type, context) -> {
            assertEquals(ComponentDefinition.class, type);
            return new ComponentDefinition("[dict:key]");
        };
        if (hostFirst) {
            yaml.registerDeserializer(ComponentDefinition.class, yamlAdapter);
            json.registerTypeAdapter(ComponentDefinition.class, jsonAdapter);
        }
        LexelGaml.registerTemplates(yaml, engine, new io.github.toxicity188.gaml.reflect.TypeToken<>() {});
        LexelGson.registerTemplates(json, engine, new com.google.gson.reflect.TypeToken<>() {});
        if (!hostFirst) {
            yaml.registerDeserializer(ComponentDefinition.class, yamlAdapter);
            json.registerTypeAdapter(ComponentDefinition.class, jsonAdapter);
        }
        var left = yaml.create().fromYaml(
            "groups:\n  hi: [custom]",
            new io.github.toxicity188.gaml.reflect.TypeToken<Messages<String>>() {}
        );
        var right = json.create().fromJson(
            "{\"groups\":{\"hi\":[\"custom\"]}}",
            new com.google.gson.reflect.TypeToken<Messages<String>>() {}
        );
        assertNotNull(left);
        assertNotNull(right);
        assertAll(
            () -> assertEquals(Component.text("host"), left.groups().get("hi").getFirst().build("p").compact()),
            () -> assertEquals(Component.text("host"), right.groups().get("hi").getFirst().build("p").compact())
        );
    }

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
        assertNotNull(yamlTemplate);
        var context = Context.of("total", 1234.5);
        for (var locale : List.of(Locale.US, Locale.GERMANY)) {
            var expected = locale.equals(Locale.US) ? "1,234.50" : "123450,0%";
            var result = Component.text(expected);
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
