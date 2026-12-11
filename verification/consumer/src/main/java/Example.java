/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import io.github.toxicity188.gaml.GamlBuilder;
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.gaml.LexelGaml;
import io.github.toxicity188.lexel.gson.LexelGson;
import io.github.toxicity188.lexel.placeholder.BuiltinPlaceholders;
import net.kyori.adventure.text.Component;

public final class Example {
    public static void main(String[] args) {
        var engine = Lexel.<Integer>builder().registerQuery("score", (p, c) -> p).create();
        var type = new TypeToken<ComponentTemplate<Integer>>() {};
        var binder = LexelGson.registerTemplates(new GsonBuilder(), engine, type).create();
        var template = binder.fromJson("\"[molang:q.score + 1]\"", type);
        if (!template.build(6).compact().equals(Component.text("7"))) {
            throw new AssertionError("Unexpected shorthand component");
        }

        var definitions = LexelGson.registerDefinitions(new GsonBuilder()).create();
        var original = new ComponentDefinition("[molang:q.score] [molang:0.125|format=\"0.0%\"]", null, "0.0");
        var restored = definitions.fromJson(definitions.toJson(original), ComponentDefinition.class);
        var yaml = LexelGaml.registerDefinitions(new GamlBuilder()).create();
        var restoredYaml = yaml.fromYaml(yaml.toYaml(original), ComponentDefinition.class);
        if (!Lexel.DEFAULT_NUMBER_FORMAT.equals(engine.numberFormat()) || !BuiltinPlaceholders.isReserved("DICT") || !original.equals(restored) || !original.equals(restoredYaml)
            || !engine.parse(restored).build(6).compact().equals(Component.text("6.0 12.5%"))) {
            throw new AssertionError("Unexpected definition round trip or numeric output");
        }
    }
}
