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
    public record Messages<P>(Map<String,List<ComponentTemplate<P>>> groups) {}

    @Test void genericFields() {
        var engine = Lexel.<String>builder().create();
        var yaml = LexelGaml.registerTemplates(new GamlBuilder(),engine,
            new io.github.toxicity188.gaml.reflect.TypeToken<>() {}).create();
        var json = LexelGson.registerTemplates(new GsonBuilder(),engine,
            new com.google.gson.reflect.TypeToken<>() {}).create();
        var left = yaml.fromYaml("groups:\n  hi:\n    - value: '<bold>Hello'",new io.github.toxicity188.gaml.reflect.TypeToken<Messages<String>>() {});
        var right = json.fromJson("{\"groups\":{\"hi\":[\"<bold>Hello\"]}}",new com.google.gson.reflect.TypeToken<Messages<String>>() {});
        assertNull(yaml.fromYaml("null", new io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<String>>() {}));
        assertNull(json.fromJson("null", new com.google.gson.reflect.TypeToken<ComponentTemplate<String>>() {}));
        assertThrows(RuntimeException.class, () -> json.fromJson("\"hi\"", new com.google.gson.reflect.TypeToken<ComponentTemplate<Integer>>() {}));
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("hi", new io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<Integer>>() {}));
        assertNotNull(left);
        assertNotNull(right);
        assertEquals(left.groups().get("hi").getFirst().build("p"),right.groups().get("hi").getFirst().build("p"));
    }

    @Test void strictDefinitionFields() {
        var yaml = LexelGaml.registerDefinitions(new GamlBuilder()).create();
        var json = LexelGson.registerDefinitions(new GsonBuilder()).create();
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("value: false",ComponentDefinition.class));
        assertThrows(RuntimeException.class, () -> json.fromJson("{\"value\":false}",ComponentDefinition.class));
        assertNull(json.fromJson("null",ComponentDefinition.class));
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("value: a\nlangs: {}",ComponentDefinition.class));
        assertThrows(RuntimeException.class, () -> yaml.fromYaml("value: a\nlang: text", ComponentDefinition.class));
        assertEquals(new ComponentDefinition("a"), yaml.fromYaml("value: a\nlang: null", ComponentDefinition.class));
        assertThrows(RuntimeException.class, () -> json.fromJson("{\"value\":\"a\",\"langs\":{}}",ComponentDefinition.class));
        var y = yaml.fromYaml("value: hello\nlang:\n  ko_kr:\n    value: hi",ComponentDefinition.class);
        var j = json.fromJson("{\"value\":\"hello\",\"lang\":{\"ko-KR\":{\"value\":\"hi\"}}}",ComponentDefinition.class);
        assertEquals(y,j);
    }
}
