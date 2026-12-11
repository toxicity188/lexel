/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.dictionary;

import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.LexelBuilder;
import io.github.toxicity188.lexel.config.ComponentDefinition;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Collects case-sensitive entries before linking. Source-backed entries compile after all
 * registrations are available, so dictionary entries may refer to later entries. Caller-provided
 * templates are stored as callbacks.
 *
 * @param <P> the player type accepted by dictionary templates
 * @since 1.0.0
 */
public final class DictionaryBuilder<P> {
    private final Map<String, java.util.function.Function<Lexel<P>, ComponentTemplate<P>>> entries = new LinkedHashMap<>();

    /**
     * Creates an empty builder for case-sensitive dictionary entries.
     *
     * @see LexelBuilder#dictionary(java.util.function.Consumer)
     * @since 1.0.0
     */
    public DictionaryBuilder() {}

    /**
     * Registers a default-language source to compile during engine creation.
     * {@snippet :
     * var engine = Lexel.<String>builder()
     *     .dictionary(d -> d.put("welcome", "[dict:greeting]!").put("greeting", "Hello"))
     *     .create();
     * }
     *
     * @param key the exact dictionary key
     * @param source the MiniMessage and bracket placeholder source
     * @return this builder
     * @throws IllegalArgumentException if the key is already registered
     * @throws NullPointerException     if the key or source is null
     * @since 1.0.0
     */
    public DictionaryBuilder<P> put(String key, String source) {
        return put(key, new ComponentDefinition(source));
    }

    /**
     * Registers a definition whose default and translated sources are compiled during engine creation.
     * {@snippet :
     * var greeting = new ComponentDefinition("Hello", Map.of(
     *     "ko_kr", new LocalizedDefinition("Hello (Korean locale)")));
     * var engine = Lexel.<String>builder().dictionary(d -> d.put("greeting", greeting)).create();
     * }
     *
     * @param key the exact dictionary key
     * @param definition the default source and localized alternatives
     * @return this builder
     * @throws IllegalArgumentException if the key is already registered
     * @throws NullPointerException     if the key or definition is null
     * @since 1.0.0
     */
    public DictionaryBuilder<P> put(String key, ComponentDefinition definition) {
        Objects.requireNonNull(definition);
        return add(key, engine -> engine.parse(definition));
    }

    /**
     * Registers a caller-provided template. The engine passes the current player and context when it
     * invokes the callback. The callback is reused by engines created from this registration.
     * {@snippet :
     * var engine = Lexel.<String>builder()
     *     .dictionary(d -> d.put("name", (name, context) -> Component.text(name)))
     *     .create();
     * var result = engine.parse("Hello [dict:name]").build("Kai");
     * }
     *
     * @param key the exact dictionary key
     * @param template the render callback to store
     * @return this builder
     * @throws IllegalArgumentException if the key is already registered
     * @throws NullPointerException     if the key or template is null
     * @since 1.0.0
     */
    public DictionaryBuilder<P> put(String key, ComponentTemplate<P> template) {
        Objects.requireNonNull(template);
        return add(key, engine -> template);
    }

    private DictionaryBuilder<P> add(String key, java.util.function.Function<Lexel<P>, ComponentTemplate<P>> factory) {
        if (entries.putIfAbsent(Objects.requireNonNull(key), factory) != null)
            throw new IllegalArgumentException("Duplicate dictionary key " + key);
        return this;
    }

    /**
     * Registers definitions in the supplied map's iteration order. If an entry fails, earlier entries
     * from the same call remain registered.
     * {@snippet :
     * var entries = Map.of("greeting", new ComponentDefinition("Hello"));
     * var engine = Lexel.<String>builder().dictionary(d -> d.putAll(entries)).create();
     * }
     *
     * @param definitions the map of exact keys to source definitions
     * @return this builder
     * @throws IllegalArgumentException if any key is already registered
     * @throws NullPointerException     if the map, a key, or a definition is null
     * @since 1.0.0
     */
    public DictionaryBuilder<P> putAll(Map<String, ComponentDefinition> definitions) {
        definitions.forEach(this::put);
        return this;
    }

    /**
     * Removes the exact key if present. A later registration can reuse that key.
     * {@snippet :
     * var engine = Lexel.<String>builder().dictionary(d -> d.put("greeting", "Hello")).create();
     * var updated = engine.newBuilder()
     *     .dictionary(d -> d.remove("greeting").put("greeting", "Welcome"))
     *     .create();
     * }
     *
     * @param key the case-sensitive key to remove
     * @return this builder
     * @since 1.0.0
     */
    public DictionaryBuilder<P> remove(String key) {
        entries.remove(key);
        return this;
    }

    /**
     * Copies this builder's registrations. Later changes to either builder's map are independent.
     * Registered callbacks remain shared.
     * {@snippet :
     * var original = new DictionaryBuilder<String>().put("greeting", "Hello");
     * var changed = original.copy().remove("greeting").put("greeting", "Welcome");
     * }
     *
     * @return a mutable builder containing the same registrations
     * @since 1.0.0
     */
    public DictionaryBuilder<P> copy() {
        var copy = new DictionaryBuilder<P>();
        copy.entries.putAll(entries);
        return copy;
    }

    /**
     * Takes a snapshot of the factories used to link dictionary entries. A source-backed factory compiles
     * against the engine supplied to it. A callback-backed factory returns its original callback.
     * {@snippet :
     * var builder = new DictionaryBuilder<String>().put("greeting", "Hello");
     * var registrations = builder.definitions();
     * }
     *
     * @return the unmodifiable map of registration factories in registration order
     * @since 1.0.0
     */
    public Map<String, java.util.function.Function<Lexel<P>, ComponentTemplate<P>>> definitions() {
        return Collections.unmodifiableMap(new LinkedHashMap<>(entries));
    }
}
