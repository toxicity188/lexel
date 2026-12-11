/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.dictionary;

import io.github.toxicity188.lexel.ComponentTemplate;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Immutable snapshot of dictionary entries linked for rendering. Dictionary keys are case-sensitive
 * and can contain dots. Caller-owned templates can retain their own state.
 *
 * @param <P> the player type accepted by the templates
 * @param entries the unmodifiable mapping of exact keys to templates in registration order
 * @since 1.0.0
 */
public record Dictionary<P>(Map<String, ComponentTemplate<P>> entries) {
    /**
     * Copies the supplied mapping, preserving its iteration order and template references.
     * {@snippet :
     * var lexel = Lexel.<String>builder().create();
     * var dictionary = new Dictionary<>(Map.of("greeting", lexel.parse("Hello")));
     * var entries = dictionary.entries();
     * }
     *
     * @param entries the map of key-to-template mappings to copy
     * @throws NullPointerException if the supplied map is null
     * @since 1.0.0
     */
    public Dictionary {
        entries = Collections.unmodifiableMap(new LinkedHashMap<>(entries));
    }

    /**
     * Looks up a compiled template using an exact key. Calling the retrieved template directly starts a
     * top-level render for engine-compiled entries.
     * {@snippet :
     * var engine = Lexel.<String>builder().dictionary(d -> d.put("greeting", "Hello")).create();
     * var greeting = engine.dictionary().get("greeting");
     * if (greeting != null) greeting.build("Kai");
     * }
     *
     * @param key the case-sensitive dictionary key
     * @return the mapped template, or {@code null} if absent
     * @since 1.0.0
     */
    public @Nullable ComponentTemplate<P> get(String key) {
        return entries.get(key);
    }

    /**
     * Checks whether the dictionary contains the exact key.
     * {@snippet :
     * var engine = Lexel.<String>builder().dictionary(d -> d.put("greeting", "Hello")).create();
     * var hasGreeting = engine.dictionary().contains("greeting"); // true
     * }
     *
     * @param key the case-sensitive dictionary key
     * @return {@code true} if the key is present
     * @since 1.0.0
     */
    public boolean contains(String key) {
        return entries.containsKey(key);
    }

    /**
     * Exposes the registered dictionary keys in registration order.
     * {@snippet :
     * var engine = Lexel.<String>builder().dictionary(d -> d.put("greeting", "Hello")).create();
     * var keys = engine.dictionary().keys();
     * }
     *
     * @return the unmodifiable key set of this snapshot
     * @since 1.0.0
     */
    public Set<String> keys() {
        return entries.keySet();
    }
}
