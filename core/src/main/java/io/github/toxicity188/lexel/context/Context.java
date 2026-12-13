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

    Context(Map<String, ?> values) {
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
     * Creates a context containing one mapping.
     *
     * @param key the case-sensitive key
     * @param value the caller-owned value
     * @return a context with that mapping
     * @throws NullPointerException if the key or value is null
     * @since 1.1.0
     */
    public static Context of(String key, Object value) {
        return new Context(Map.of(key, value));
    }

    /**
     * Copies mappings without copying the objects they reference.
     *
     * @param values the mappings to copy
     * @return an immutable, shallow snapshot
     * @throws NullPointerException if the map, a key or a value is null
     * @since 1.1.0
     */
    public static Context of(Map<String, ?> values) {
        return values.isEmpty() ? empty() : new Context(values);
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
        return builder().putAll(this);
    }

    /**
     * Adds or replaces a mapping without modifying this context.
     *
     * @param key the case-sensitive key
     * @param value the caller-owned value
     * @return the updated snapshot
     * @throws NullPointerException if the key or value is null
     * @since 1.1.0
     */
    public Context with(String key, Object value) {
        return toBuilder().put(key, value).build();
    }

    /**
     * Removes a mapping without modifying this context.
     *
     * @param key the case-sensitive key
     * @return the updated snapshot, or this context when the key is absent
     * @throws NullPointerException if the key is null
     * @since 1.1.0
     */
    public Context without(String key) {
        return contains(key) ? toBuilder().remove(key).build() : this;
    }

    /**
     * Combines two snapshots. The supplied context wins on matching keys.
     *
     * @param other the mappings to overlay
     * @return the merged context without modifying either input
     * @throws NullPointerException if the other context is null
     * @since 1.1.0
     */
    public Context merge(Context other) {
        if (other.isEmpty()) return this;
        return isEmpty() ? other : toBuilder().putAll(other).build();
    }

    /**
     * Counts the keys in this snapshot.
     *
     * @return the number of mappings
     * @since 1.1.0
     */
    public int size() {
        return values.size();
    }

    /**
     * Checks whether the context is empty.
     *
     * @return whether this context has no mappings
     * @since 1.1.0
     */
    public boolean isEmpty() {
        return values.isEmpty();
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
        if (!type.isInstance(value)) {
            throw new ClassCastException(key + " requires " + type.getName());
        }
        return type.cast(value);
    }

    /**
     * Compares mappings using {@link Map#equals(Object)}. Stored objects retain their own equality semantics.
     *
     * @param other the object to compare
     * @return whether both contexts contain equal mappings
     * @since 1.1.0
     */
    @Override
    public boolean equals(@Nullable Object other) {
        return other instanceof Context context && values.equals(context.values);
    }

    /**
     * @return the map hash code, which can change when stored objects are mutated
     * @since 1.1.0
     */
    @Override
    public int hashCode() {
        return values.hashCode();
    }
}
