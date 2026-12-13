/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.reflect.TypeToken;
import io.github.toxicity188.gaml.GamlBuilder;
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.context.Context;
import io.github.toxicity188.lexel.gaml.LexelGaml;
import io.github.toxicity188.lexel.gson.LexelGson;
import io.github.toxicity188.lexel.placeholder.BuiltinPlaceholders;
import net.kyori.adventure.text.Component;

import java.util.List;
import java.util.Map;

public final class Example {
    public record Messages<P>(Map<String, List<ComponentTemplate<P>>> groups) {}

    public static void main(String[] args) {
        var engine = Lexel.<Integer>builder()
            .registerQueries(Map.of("score", (player, context) -> player))
            .registerPlaceholders(Map.of("label", key -> ComponentTemplate.constant(Component.text(key))))
            .registerNumericPlaceholders(Map.of(
                "total", key -> (player, context) -> player + context.get(key, Integer.class)
            ))
            .dictionary(Map.of("status", new ComponentDefinition("[label:Score] [total:bonus]")))
            .create();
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
        if (!Lexel.DEFAULT_NUMBER_FORMAT.equals(engine.numberFormat()) || !BuiltinPlaceholders.isReserved("DICT")
            || !original.equals(restored) || !original.equals(restoredYaml)
            || !engine.parse(restored).build(6).compact().equals(Component.text("6.0 12.5%"))) {
            throw new AssertionError("Unexpected definition round trip or numeric output");
        }

        var source = new ComponentDefinition("[dict:status]");
        JsonDeserializer<ComponentDefinition> adapter = (node, target, context) -> source;
        var jsonBuilder = new GsonBuilder().registerTypeAdapter(ComponentDefinition.class, adapter);
        var jsonMessages = LexelGson.registerTemplates(jsonBuilder, engine, type).create().fromJson(
            "{\"groups\":{\"main\":[\"custom\"]}}",
            new TypeToken<Messages<Integer>>() {}
        );
        var yamlBuilder = new GamlBuilder()
            .registerDeserializer(ComponentDefinition.class, (node, target, context) -> source);
        var yamlMessages = LexelGaml.registerTemplates(
            yamlBuilder,
            engine,
            new io.github.toxicity188.gaml.reflect.TypeToken<>() {}
        ).create().fromYaml(
            "groups:\n  main: [custom]",
            new io.github.toxicity188.gaml.reflect.TypeToken<Messages<Integer>>() {}
        );
        var values = Context.of(Map.of("bonus", 1)).merge(Context.of("bonus", 2));
        var combined = jsonMessages.groups().get("main").getFirst()
            .map(component -> component.append(Component.text(" / ")))
            .append(yamlMessages.groups().get("main").getFirst())
            .compact();
        if (!Component.text("Score 8 / Score 8").equals(combined.build(6, values))) {
            throw new AssertionError("Nested templates did not use host definitions");
        }
    }
}
