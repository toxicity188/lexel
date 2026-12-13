/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.gaml;

import io.github.toxicity188.gaml.GamlBuilder;
import io.github.toxicity188.gaml.adapter.YamlDeserializer;
import io.github.toxicity188.gaml.adapter.YamlSerializer;
import io.github.toxicity188.gaml.annotation.SerializedName;
import io.github.toxicity188.gaml.annotation.YamlNonNull;
import io.github.toxicity188.gaml.annotation.YamlNullable;
import io.github.toxicity188.gaml.reflect.TypeToken;
import io.github.toxicity188.gaml.tree.YamlElement;
import io.github.toxicity188.gaml.tree.YamlMapping;
import io.github.toxicity188.gaml.tree.YamlNull;
import io.github.toxicity188.gaml.tree.YamlScalar;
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
 * Provides YAML adapters for source definitions and deserializers for executable templates. Load dictionary
 * definitions before creating the engine, then register template adapters against that engine. The
 * binder handles explicit nulls. Duplicate input names that the binder has already overwritten are
 * outside the tree adapters' view.
 *
 * @since 1.0.0
 */
public final class LexelGaml {
    private static final Set<String> DEFINITION_FIELDS = Set.of("value", "lang", "number-format");
    private static final Set<String> TRANSLATION_FIELDS = Set.of("value", "number-format");

    private LexelGaml() {}

    private record RawDefinition(
        @SerializedName("value") @YamlNonNull String value,
        @SerializedName("lang") @YamlNullable @Nullable Map<String, RawTranslation> lang,
        @SerializedName("number-format") @YamlNullable @Nullable String numberFormat
    ) {
        ComponentDefinition toDefinition() {
            var translations = new LinkedHashMap<String, LocalizedDefinition>();
            if (lang != null) {
                lang.forEach((tag, translation) ->
                    translations.put(tag, Objects.requireNonNull(translation, "Null translation at lang." + tag).toDefinition()));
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
        @SerializedName("value") @YamlNonNull String value,
        @SerializedName("number-format") @YamlNullable @Nullable String numberFormat
    ) {
        LocalizedDefinition toDefinition() {
            return new LocalizedDefinition(value, numberFormat);
        }
    }

    private static boolean isString(@Nullable YamlElement node) {
        return node instanceof YamlScalar scalar && scalar.value() instanceof String;
    }

    private static void validateFields(Map<String, YamlElement> fields, String path, Set<String> allowed) {
        for (var field : fields.keySet()) {
            if (!allowed.contains(field)) throw new IllegalArgumentException("Unexpected field " + path + field);
        }
        validateString(fields.get("value"), path + "value");
        validateString(fields.get("number-format"), path + "number-format");
    }

    private static void validateString(@Nullable YamlElement node, String path) {
        switch (node) {
            case null -> {}
            case YamlNull ignored -> {}
            case YamlElement value -> {
                if (!isString(value)) throw new IllegalArgumentException("Expected string at " + path);
            }
        }
    }

    private static void validateDefinition(YamlElement node) {
        if (!(node instanceof YamlMapping mapping)) return;
        var fields = mapping.entries();
        validateFields(fields, "", DEFINITION_FIELDS);
        if (fields.get("lang") instanceof YamlMapping lang) {
            lang.entries().forEach((tag, translation) -> {
                if (translation instanceof YamlMapping entry) {
                    validateFields(entry.entries(), "lang." + tag + ".", TRANSLATION_FIELDS);
                }
            });
        }
    }

    /**
     * Creates a strict adapter for a string shorthand or a definition mapping. A definition requires a
     * string {@code value} and can include an optional {@code lang} mapping. Each translation requires a
     * string {@code value}. Both levels accept an optional string {@code number-format} pattern.
     * Unknown fields and non-string values cause validation errors. Malformed
     * definition errors include the binder path and underlying cause.
     * {@snippet :
     * var builder = new GamlBuilder();
     * builder.registerDeserializer(ComponentDefinition.class, LexelGaml.definitionDeserializer());
     * var definition = builder.create().fromYaml("value: Hello", ComponentDefinition.class);
     * }
     *
     * @return a deserializer that produces immutable definition data
     * @since 1.0.0
     */
    public static YamlDeserializer<ComponentDefinition> definitionDeserializer() {
        return (node, type, context) -> {
            try {
                if (isString(node)) return new ComponentDefinition((String) ((YamlScalar) node).value());
                validateDefinition(node);
                RawDefinition raw = context.deserialize(node, RawDefinition.class);
                return Objects.requireNonNull(raw).toDefinition();
            } catch (RuntimeException failure) {
                throw new IllegalArgumentException("Invalid definition at " + context.path(), failure);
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
     * var builder = LexelGaml.registerDefinitions(new GamlBuilder());
     * builder.registerDeserializer(type, LexelGaml.templateDeserializer(engine));
     * var template = builder.create().fromYaml("'Hello [context:name]'", type);
     * }
     *
     * @param <P> the player type accepted by the templates
     * @param engine the engine used to compile decoded definitions
     * @return a deserializer bound to the supplied engine
     * @throws NullPointerException if the engine is null
     * @since 1.0.0
     */
    public static <P> YamlDeserializer<ComponentTemplate<P>> templateDeserializer(Lexel<P> engine) {
        Objects.requireNonNull(engine);
        return (node, type, context) -> {
            ComponentDefinition definition = context.deserialize(node, ComponentDefinition.class);
            return engine.parse(Objects.requireNonNull(definition, "Null template definition"));
        };
    }

    /**
     * Creates a serializer that writes source definitions as mappings with canonical field names.
     * A null definition is written as a YAML null.
     *
     * @return a serializer for immutable definition data
     * @since 1.0.1
     */
    public static YamlSerializer<ComponentDefinition> definitionSerializer() {
        return (definition, type, context) -> {
            if (definition == null) return new YamlNull();
            return context.serialize(RawDefinition.from(definition), RawDefinition.class);
        };
    }

    /**
     * Registers the definition serializer and deserializer on the supplied builder. Use the resulting binder to load
     * dictionary definitions before engine creation.
     * {@snippet :
     * var definitions = LexelGaml.registerDefinitions(new GamlBuilder()).create();
     * var entries = definitions.fromYaml("greeting: Hello",
     *     new TypeToken<Map<String, ComponentDefinition>>() {});
     * var engine = Lexel.<String>builder().dictionary(d -> d.putAll(entries)).create();
     * }
     *
     * @param builder the mutable binder builder receiving the adapter
     * @return the supplied builder
     * @throws NullPointerException if the builder is null
     * @since 1.0.0
     */
    public static GamlBuilder registerDefinitions(GamlBuilder builder) {
        return builder.registerDeserializer(ComponentDefinition.class, definitionDeserializer())
            .registerSerializer(ComponentDefinition.class, definitionSerializer());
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
     * var binder = LexelGaml.registerTemplates(new GamlBuilder(), engine, type).create();
     * var messages = binder.fromYaml("groups:\n  welcome: ['Hello [context:name]']",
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
    public static <P> GamlBuilder registerTemplates(
        GamlBuilder builder,
        Lexel<P> engine,
        TypeToken<ComponentTemplate<P>> type
    ) {
        // ComponentDefinition is final. Hierarchy registration gives exact adapters priority.
        return builder.registerTypeHierarchyAdapter(ComponentDefinition.class, definitionDeserializer())
            .registerDeserializer(type, templateDeserializer(engine));
    }
}
