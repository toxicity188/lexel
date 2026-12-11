/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.gaml;

import io.github.toxicity188.lexel.*;
import io.github.toxicity188.lexel.config.*;
import java.util.*;
import io.github.toxicity188.gaml.*;
import io.github.toxicity188.gaml.adapter.*;
import io.github.toxicity188.gaml.tree.*;
import io.github.toxicity188.gaml.reflect.TypeToken;

/**
 * Provides YAML deserializers for source definitions and executable templates. Load dictionary
 * definitions before creating the engine, then register template adapters against that engine. The
 * binder handles explicit nulls. Duplicate input names that the binder has already overwritten are
 * outside the tree adapters' view.
 *
 * @since 1.0.0
 */
public final class LexelGaml {
    private LexelGaml() {}

    private static Map<String,YamlElement> fields(YamlElement node) {
        if (node instanceof YamlMapping mapping)
            return mapping.entries();
        throw new IllegalArgumentException("Expected mapping");
    }

    private static String string(@org.jetbrains.annotations.Nullable YamlElement node) {
        if (node instanceof YamlScalar scalar && scalar.value() instanceof String value)
            return value;
        throw new IllegalArgumentException("Expected string value");
    }

    private static @org.jetbrains.annotations.Nullable String numberFormat(@org.jetbrains.annotations.Nullable YamlElement node) {
        return node == null || node instanceof YamlNull ? null : string(node);
    }

    private static ComponentDefinition decode(YamlElement node) {
        if (node instanceof YamlScalar) return new ComponentDefinition(string(node));
        var fields = fields(node);
        if (!Set.of("value", "lang", "number-format").containsAll(fields.keySet()))
            throw new IllegalArgumentException("Unexpected definition field in " + fields.keySet());
        var translations = new LinkedHashMap<String,LocalizedDefinition>();
        switch (fields.get("lang")) {
            case null -> {}
            case YamlNull ignored -> {}
            case YamlElement lang -> fields(lang).forEach((tag, translation) -> {
                var entry = fields(translation);
                if (!Set.of("value", "number-format").containsAll(entry.keySet())) throw new IllegalArgumentException("Unexpected translation field under " + tag);
                translations.put(tag, new LocalizedDefinition(string(entry.get("value")), numberFormat(entry.get("number-format"))));
            });
        }
        return new ComponentDefinition(string(fields.get("value")), translations, numberFormat(fields.get("number-format")));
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
        return (node,type,context) -> {
            try { return decode(node); }
            catch (RuntimeException ex) { throw new IllegalArgumentException("Invalid definition at " + context.path(), ex); }
        };
    }

    /**
     * Creates an adapter that decodes a definition and compiles it against the supplied engine during
     * deserialization. The resulting template takes its player and context at render time.
     * {@snippet :
     * var engine = Lexel.<String>builder().create();
     * var type = new TypeToken<ComponentTemplate<String>>() {};
     * var builder = new GamlBuilder();
     * builder.registerDeserializer(type, LexelGaml.templateDeserializer(engine));
     * var template = builder.create().fromYaml("'Hello [context:name]'", type);
     * }
     *
     * @param <P> the player type accepted by the templates
     * @param engine the engine used to compile decoded definitions
     * @return a deserializer bound to the supplied engine
     * @since 1.0.0
     */
    public static <P> YamlDeserializer<ComponentTemplate<P>> templateDeserializer(Lexel<P> engine) {
        return (node,type,context) -> engine.parse(Objects.requireNonNull(definitionDeserializer().deserialize(node,type,context)));
    }

    /**
     * Registers the definition adapter on the supplied builder. Use the resulting binder to load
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
        return builder.registerDeserializer(ComponentDefinition.class, definitionDeserializer());
    }

    /**
     * Registers the template adapter for the exact player-parameterized type. The same registration
     * applies when that type appears inside nested records, maps, and lists.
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
    public static <P> GamlBuilder registerTemplates(GamlBuilder builder, Lexel<P> engine, TypeToken<ComponentTemplate<P>> type) {
        return builder.registerDeserializer(type, templateDeserializer(engine));
    }
}
