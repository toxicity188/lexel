/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.context;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Collects case-sensitive render inputs. Each build copies the mappings while retaining the original
 * value objects.
 *
 * @since 1.0.0
 */
public final class ContextBuilder {
    private final HashMap<String, Object> values = new HashMap<>();

    /**
     * Creates an empty builder for case-sensitive render inputs.
     *
     * @see Context#builder()
     * @since 1.0.0
     */
    public ContextBuilder() {}

    /**
     * Adds a mapping or replaces the value under the exact key.
     * {@snippet :
     * var context = Context.builder().put("score", 7).build();
     * }
     *
     * @param key the case-sensitive context key
     * @param value the object to store
     * @return this builder
     * @throws NullPointerException if the key or value is null
     * @since 1.0.0
     */
    public ContextBuilder put(String key, Object value) {
        values.put(Objects.requireNonNull(key), Objects.requireNonNull(value));
        return this;
    }

    /**
     * Copies all mappings, replacing matching keys after validating the entire map.
     *
     * @param entries the mappings to copy
     * @return this builder
     * @throws NullPointerException if the map, a key or a value is null
     * @since 1.1.0
     */
    public ContextBuilder putAll(Map<String, ?> entries) {
        values.putAll(Map.copyOf(entries));
        return this;
    }

    /**
     * Copies the context's mappings, replacing matching keys.
     *
     * @param context the context to copy
     * @return this builder
     * @throws NullPointerException if the context is null
     * @since 1.1.0
     */
    public ContextBuilder putAll(Context context) {
        return putAll(context.values());
    }

    /**
     * Removes the mapping under the exact key, if present.
     * {@snippet :
     * var context = Context.builder().put("score", 7).remove("score").build();
     * }
     *
     * @param key the case-sensitive context key
     * @return this builder
     * @throws NullPointerException if the key is null
     * @since 1.0.0
     */
    public ContextBuilder remove(String key) {
        values.remove(Objects.requireNonNull(key));
        return this;
    }

    /**
     * Copies the current mappings into an immutable context independent of later builder changes.
     * {@snippet :
     * var builder = Context.builder().put("score", 7);
     * var first = builder.build();
     * var second = builder.put("score", 8).build();
     * }
     *
     * @return a shallow snapshot of the current mappings
     * @since 1.0.0
     */
    public Context build() {
        return Context.of(values);
    }
}
