/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.gson;

import io.github.toxicity188.lexel.*;
import io.github.toxicity188.lexel.config.*;
import java.util.*;
import com.google.gson.*;
import com.google.gson.reflect.TypeToken;

/**
 * Provides JSON deserializers for source definitions and executable templates. Load dictionary
 * definitions before creating the engine, then register template adapters against that engine. The
 * binder handles explicit nulls. Duplicate input names that the binder has already overwritten are
 * outside the tree adapters' view.
 *
 * @since 1.0.0
 */
public final class LexelGson {
    private LexelGson() {}

    private static Map<String,JsonElement> fields(JsonElement node) {
        if (node.isJsonObject())
            return node.getAsJsonObject().asMap();
        throw new IllegalArgumentException("Expected mapping");
    }

    private static String string(@org.jetbrains.annotations.Nullable JsonElement node) {
        if (node != null && node.isJsonPrimitive() && node.getAsJsonPrimitive().isString())
            return node.getAsString();
        throw new IllegalArgumentException("Expected string value");
    }

    private static @org.jetbrains.annotations.Nullable String numberFormat(@org.jetbrains.annotations.Nullable JsonElement node) {
        return node == null || node.isJsonNull() ? null : string(node);
    }

    private static ComponentDefinition decode(JsonElement node) {
        if (node.isJsonPrimitive()) return new ComponentDefinition(string(node));
        var fields = fields(node);
        if (!Set.of("value", "lang", "number-format").containsAll(fields.keySet()))
            throw new IllegalArgumentException("Unexpected definition field in " + fields.keySet());
        var translations = new LinkedHashMap<String,LocalizedDefinition>();
        var lang = fields.get("lang");
        if (lang != null && !lang.isJsonNull())
            fields(lang).forEach((tag, translation) -> {
                var entry = fields(translation);
                if (!Set.of("value", "number-format").containsAll(entry.keySet())) throw new IllegalArgumentException("Unexpected translation field under " + tag);
                translations.put(tag, new LocalizedDefinition(string(entry.get("value")), numberFormat(entry.get("number-format"))));
            });
        return new ComponentDefinition(string(fields.get("value")), translations, numberFormat(fields.get("number-format")));
    }

    /**
     * Creates a strict adapter for a string shorthand or a definition object. A definition requires a
     * string {@code value} and can include an optional {@code lang} object. Each translation requires a
     * string {@code value}. Both levels accept an optional string {@code number-format} pattern.
     * Unknown fields and non-string values cause validation errors. Malformed
     * definition errors retain the underlying cause. Tree decoding has access to the current definition
     * but may lack its full input path.
     * {@snippet :
     * var builder = new GsonBuilder();
     * builder.registerTypeAdapter(ComponentDefinition.class, LexelGson.definitionDeserializer());
     * var definition = builder.create().fromJson("{\"value\":\"Hello\"}", ComponentDefinition.class);
     * }
     *
     * @return a deserializer that produces immutable definition data
     * @since 1.0.0
     */
    public static JsonDeserializer<ComponentDefinition> definitionDeserializer() {
        return (node,type,context) -> {
            try { return decode(node); }
            catch (RuntimeException ex) { throw new IllegalArgumentException("Invalid definition" , ex); }
        };
    }

    /**
     * Creates an adapter that decodes a definition and compiles it against the supplied engine during
     * deserialization. The resulting template takes its player and context at render time.
     * {@snippet :
     * var engine = Lexel.<String>builder().create();
     * var type = new TypeToken<ComponentTemplate<String>>() {};
     * var builder = new GsonBuilder();
     * builder.registerTypeAdapter(type.getType(), LexelGson.templateDeserializer(engine));
     * var template = builder.create().fromJson("\"Hello [context:name]\"", type);
     * }
     *
     * @param <P> the player type accepted by the templates
     * @param engine the engine used to compile decoded definitions
     * @return a deserializer bound to the supplied engine
     * @since 1.0.0
     */
    public static <P> JsonDeserializer<ComponentTemplate<P>> templateDeserializer(Lexel<P> engine) {
        return (node,type,context) -> engine.parse(definitionDeserializer().deserialize(node,type,context));
    }

    /**
     * Registers the definition adapter on the supplied builder. Use the resulting binder to load
     * dictionary definitions before engine creation.
     * {@snippet :
     * var definitions = LexelGson.registerDefinitions(new GsonBuilder()).create();
     * var entries = definitions.fromJson("{\"greeting\":\"Hello\"}",
     *     new TypeToken<Map<String, ComponentDefinition>>() {});
     * var engine = Lexel.<String>builder().dictionary(d -> d.putAll(entries)).create();
     * }
     *
     * @param builder the mutable binder builder receiving the adapter
     * @return the supplied builder
     * @throws NullPointerException if the builder is null
     * @since 1.0.0
     */
    public static GsonBuilder registerDefinitions(GsonBuilder builder) {
        return builder.registerTypeAdapter(ComponentDefinition.class, definitionDeserializer());
    }

    /**
     * Registers the template adapter for the exact player-parameterized type. The same registration
     * applies when that type appears inside nested records, maps, and lists.
     * {@snippet :
     * record Messages<P>(Map<String, List<ComponentTemplate<P>>> groups) {}
     * var engine = Lexel.<String>builder().create();
     * var type = new TypeToken<ComponentTemplate<String>>() {};
     * var binder = LexelGson.registerTemplates(new GsonBuilder(), engine, type).create();
     * var messages = binder.fromJson("{\"groups\":{\"welcome\":[\"Hello [context:name]\"]}}",
     *     new TypeToken<Messages<String>>() {});
     * }
     *
     * @param <P> the player type accepted by the templates
     * @param builder the mutable binder builder receiving the adapter
     * @param engine the engine used to compile decoded definitions
     * @param type the token for the exact {@code ComponentTemplate<P>} type
     * @return the supplied builder
     * @since 1.0.0
     */
    public static <P> GsonBuilder registerTemplates(GsonBuilder builder, Lexel<P> engine, TypeToken<ComponentTemplate<P>> type) {
        return builder.registerTypeAdapter(type.getType(), templateDeserializer(engine));
    }
}
