/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.gson;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;
import com.google.gson.annotations.SerializedName;
import com.google.gson.reflect.TypeToken;
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.config.LocalizedDefinition;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jetbrains.annotations.Nullable;

/**
 * Provides JSON adapters for source definitions and deserializers for executable templates. Load dictionary
 * definitions before creating the engine, then register template adapters against that engine. The
 * binder handles explicit nulls. Duplicate input names that the binder has already overwritten are
 * outside the tree adapters' view.
 *
 * @since 1.0.0
 */
public final class LexelGson {
    private static final Set<String> DEFINITION_FIELDS = Set.of("value", "lang", "number-format");
    private static final Set<String> TRANSLATION_FIELDS = Set.of("value", "number-format");

    private LexelGson() {}

    private record RawDefinition(
        @SerializedName("value") String value,
        @SerializedName("lang") @Nullable Map<String, RawTranslation> lang,
        @SerializedName("number-format") @Nullable String numberFormat
    ) {
        ComponentDefinition toDefinition() {
            var translations = new LinkedHashMap<String, LocalizedDefinition>();
            if (lang != null) {
                lang.forEach((tag, translation) ->
                    translations.put(tag, new LocalizedDefinition(translation.value(), translation.numberFormat())));
            }
            return new ComponentDefinition(value, translations, numberFormat);
        }

        static RawDefinition from(ComponentDefinition definition) {
            var translations = new LinkedHashMap<String, RawTranslation>();
            definition.lang().forEach((tag, translation) ->
                translations.put(tag, new RawTranslation(translation.value(), translation.numberFormat())));
            return new RawDefinition(definition.value(), translations, definition.numberFormat());
        }
    }

    private record RawTranslation(
        @SerializedName("value") String value,
        @SerializedName("number-format") @Nullable String numberFormat
    ) {}

    private static Map<String, JsonElement> fields(JsonElement node) {
        if (node instanceof JsonObject mapping) return mapping.asMap();
        throw new IllegalArgumentException("Expected mapping");
    }

    private static boolean isString(@Nullable JsonElement node) {
        return node instanceof JsonPrimitive primitive && primitive.isString();
    }

    private static void validateFields(Map<String, JsonElement> fields, String path, Set<String> allowed) {
        for (var field : fields.keySet()) {
            if (!allowed.contains(field)) throw new IllegalArgumentException("Unexpected field " + path + field);
        }
        if (!isString(fields.get("value"))) throw new IllegalArgumentException("Expected string at " + path + "value");
        var pattern = fields.get("number-format");
        if (pattern != null && !pattern.isJsonNull() && !isString(pattern)) {
            throw new IllegalArgumentException("Expected string at " + path + "number-format");
        }
    }

    private static void validateDefinition(JsonElement node) {
        var fields = fields(node);
        validateFields(fields, "", DEFINITION_FIELDS);
        var lang = fields.get("lang");
        if (lang != null && !lang.isJsonNull()) {
            fields(lang).forEach((tag, translation) ->
                validateFields(fields(translation), "lang." + tag + ".", TRANSLATION_FIELDS));
        }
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
        return (node, type, context) -> {
            try {
                if (isString(node)) return new ComponentDefinition(node.getAsString());
                validateDefinition(node);
                RawDefinition raw = context.deserialize(node, RawDefinition.class);
                return Objects.requireNonNull(raw).toDefinition();
            } catch (RuntimeException failure) {
                throw new IllegalArgumentException("Invalid definition", failure);
            }
        };
    }

    /**
     * Creates an adapter that decodes a definition and compiles it against the supplied engine during
     * deserialization. The binder must supply a {@link ComponentDefinition} deserializer when
     * registering this adapter directly. Use {@link #registerTemplates} for automatic defaults.
     * The resulting template takes its player and context at render time.
     * {@snippet :
     * var engine = Lexel.<String>builder().create();
     * var type = new TypeToken<ComponentTemplate<String>>() {};
     * var builder = LexelGson.registerDefinitions(new GsonBuilder());
     * builder.registerTypeAdapter(type.getType(), LexelGson.templateDeserializer(engine));
     * var template = builder.create().fromJson("\"Hello [context:name]\"", type);
     * }
     *
     * @param <P> the player type accepted by the templates
     * @param engine the engine used to compile decoded definitions
     * @return a deserializer bound to the supplied engine
     * @throws NullPointerException if the engine is null
     * @since 1.0.0
     */
    public static <P> JsonDeserializer<ComponentTemplate<P>> templateDeserializer(Lexel<P> engine) {
        Objects.requireNonNull(engine);
        return (node, type, context) -> {
            ComponentDefinition definition = context.deserialize(node, ComponentDefinition.class);
            return engine.parse(Objects.requireNonNull(definition, "Null template definition"));
        };
    }

    /**
     * Creates a serializer that writes source definitions as mappings with canonical field names.
     *
     * @return a serializer for immutable definition data
     * @since 1.0.1
     */
    public static JsonSerializer<ComponentDefinition> definitionSerializer() {
        return (definition, type, context) -> context.serialize(RawDefinition.from(definition), RawDefinition.class);
    }

    /**
     * Registers the definition serializer and deserializer on the supplied builder. Use the resulting binder to load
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
        return builder.registerTypeAdapter(ComponentDefinition.class, definitionDeserializer())
            .registerTypeAdapter(ComponentDefinition.class, definitionSerializer());
    }

    /**
     * Registers the template adapter for the exact player-parameterized type. The same registration
     * applies when that type appears inside nested records, maps, and lists. The binder resolves
     * definitions using its own adapters. An exact {@link ComponentDefinition} deserializer takes
     * precedence over the default shorthand and mapping deserializer in either registration order.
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
    public static <P> GsonBuilder registerTemplates(
        GsonBuilder builder,
        Lexel<P> engine,
        TypeToken<ComponentTemplate<P>> type
    ) {
        // ComponentDefinition is final. Hierarchy registration gives exact adapters priority.
        return builder.registerTypeHierarchyAdapter(ComponentDefinition.class, definitionDeserializer())
            .registerTypeAdapter(type.getType(), templateDeserializer(engine));
    }
}
