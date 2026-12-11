/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.context;

import org.jetbrains.annotations.Nullable;

import java.util.Map;

/**
 * Immutable, shallow snapshot of case-sensitive inputs for one render. Objects stored in the context
 * remain caller-owned. Context placeholders accept strings, characters, numbers, booleans, and
 * Adventure {@code ComponentLike} values. Custom callbacks can read other object types.
 *
 * @since 1.0.0
 */
public final class Context {
    private static final Context EMPTY = new Context(Map.of());
    private final Map<String, Object> values;

    Context(Map<String, Object> values) {
        this.values = Map.copyOf(values);
    }

    /**
     * Provides the shared immutable context with no mappings.
     * {@snippet :
     * var template = Lexel.<String>builder().create().parse("<green>Hello");
     * var result = template.build("Kai", Context.empty());
     * }
     *
     * @return the empty context
     * @since 1.0.0
     */
    public static Context empty() {
        return EMPTY;
    }

    /**
     * Starts a mutable builder with no mappings.
     * {@snippet :
     * var context = Context.builder().put("score", 7).build();
     * }
     *
     * @return a new empty context builder
     * @since 1.0.0
     */
    public static ContextBuilder builder() {
        return new ContextBuilder();
    }

    /**
     * Copies the current mappings into an independent builder. Stored objects are shared with the
     * original context.
     * {@snippet :
     * var context = Context.builder().put("score", 7).build();
     * var updated = context.toBuilder().put("score", 8).build();
     * }
     *
     * @return a mutable builder initialized with this context's values
     * @since 1.0.0
     */
    public ContextBuilder toBuilder() {
        var builder = builder();
        values.forEach(builder::put);
        return builder;
    }

    /**
     * Exposes this context's mappings for inspection by callers and callbacks.
     * {@snippet :
     * var context = Context.builder().put("score", 7).build();
     * var values = context.values();
     * }
     *
     * @return the unmodifiable map with the original object values
     * @since 1.0.0
     */
    public Map<String, Object> values() {
        return values;
    }

    /**
     * Checks for an exact case-sensitive key.
     * {@snippet :
     * var context = Context.builder().put("score", 7).build();
     * var hasScore = context.contains("score"); // true
     * }
     *
     * @param key the context key to look up
     * @return {@code true} if the key has a mapping
     * @throws NullPointerException if the key is null
     * @since 1.0.0
     */
    public boolean contains(String key) {
        return values.containsKey(key);
    }

    /**
     * Looks up the original object for an exact case-sensitive key.
     * {@snippet :
     * var context = Context.builder().put("score", 7).build();
     * var score = context.get("score");
     * }
     *
     * @param key the context key to look up
     * @return the stored object, or {@code null} if the key is absent
     * @throws NullPointerException if the key is null
     * @since 1.0.0
     */
    public @Nullable Object get(String key) {
        return values.get(key);
    }

    /**
     * Looks up a value and checks that it is an instance of the supplied type.
     * {@snippet :
     * var context = Context.builder().put("score", 7).build();
     * Integer score = context.get("score", Integer.class);
     * }
     *
     * @param <T> the requested value type
     * @param key the case-sensitive context key to look up
     * @param type the class used to check and cast the value
     * @return the typed value, or {@code null} if the key is absent
     * @throws ClassCastException   if the stored value has an incompatible type
     * @throws NullPointerException if the key is null, or if the type is null for a present key
     * @since 1.0.0
     */
    public <T> @Nullable T get(String key, Class<T> type) {
        var value = get(key);
        if (value == null) return null;
        if (!type.isInstance(value))
            throw new ClassCastException(key + " requires " + type.getName());
        return type.cast(value);
    }
}
