/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import io.github.toxicity188.lexel.dictionary.DictionaryBuilder;
import io.github.toxicity188.lexel.localization.LocaleProvider;
import io.github.toxicity188.lexel.molang.QueryProvider;
import io.github.toxicity188.lexel.placeholder.BuiltinPlaceholders;
import io.github.toxicity188.lexel.placeholder.NumericPlaceholderResolver;
import io.github.toxicity188.lexel.placeholder.PlaceholderResolver;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Configures an engine before creation. Each engine gets an independent snapshot of registrations and
 * dictionary definitions. The builder is mutable, and callback objects retain their caller-owned
 * state.
 *
 * @param <P> the player type used by the engine
 * @since 1.0.0
 */
public class LexelBuilder<P> {
    private static final NumberPattern DEFAULT_NUMBER_PATTERN = new NumberPattern(Lexel.DEFAULT_NUMBER_FORMAT);

    MiniMessage mini = MiniMessage.miniMessage();
    LocaleProvider<P> locale = player -> null;
    DictionaryBuilder<P> dictionary = new DictionaryBuilder<>();
    final Map<String, PlaceholderResolver<P>> placeholders = new HashMap<>();
    @Nullable NumberPattern numberFormat = DEFAULT_NUMBER_PATTERN;
    final Map<String, NumericPlaceholderResolver<P>> numericPlaceholders = new HashMap<>();
    final Map<String, QueryProvider<P>> queries = new HashMap<>();

    /**
     * Creates a builder with standard MiniMessage, default-language rendering, and no custom registrations.
     *
     * @see Lexel#builder()
     * @since 1.0.0
     */
    public LexelBuilder() {}

    /**
     * Sets the MiniMessage instance used to deserialize static and dynamic templates.
     * {@snippet :
     * var engine = Lexel.<String>builder().miniMessage(MiniMessage.miniMessage()).create();
     * var template = engine.parse("<green>Hello");
     * }
     *
     * @param value the MiniMessage instance to use
     * @return this builder
     * @throws NullPointerException if the instance is null
     * @since 1.0.0
     */
    public LexelBuilder<P> miniMessage(MiniMessage value) {
        mini = Objects.requireNonNull(value);
        return this;
    }

    /**
     * Sets the provider consulted once per top-level render. A null locale selects default sources,
     * including in nested dictionary entries.
     * {@snippet :
     * var engine = Lexel.<String>builder().localeProvider(name -> Locale.KOREA).create();
     * }
     *
     * @param value the provider that resolves the current player's locale
     * @return this builder
     * @throws NullPointerException if the provider is null
     * @since 1.0.0
     */
    public LexelBuilder<P> localeProvider(LocaleProvider<P> value) {
        locale = Objects.requireNonNull(value);
        return this;
    }

    /**
     * Applies a contribution to this builder's dictionary immediately. Entries from all contributions are
     * available when the engine links references, allowing forward references.
     * {@snippet :
     * var engine = Lexel.<String>builder()
     *     .dictionary(d -> d.put("welcome", "[dict:greeting]!").put("greeting", "Hello"))
     *     .create();
     * }
     *
     * @param configure the callback that adds or removes dictionary entries
     * @return this builder
     * @throws IllegalArgumentException if the contribution adds a duplicate key
     * @throws NullPointerException     if the callback is null
     * @since 1.0.0
     */
    public LexelBuilder<P> dictionary(Consumer<DictionaryBuilder<P>> configure) {
        configure.accept(dictionary);
        return this;
    }

    static String name(String key) {
        if (!key.matches("[A-Za-z_][A-Za-z_0-9]*")) throw new IllegalArgumentException("Invalid identifier " + key);
        return key.toLowerCase(Locale.ROOT);
    }

    /**
     * Registers a factory that compiles each occurrence of a custom bracket placeholder. The factory's
     * returned template receives the player and context during rendering.
     * {@snippet :
     * var engine = Lexel.<String>builder()
     *     .registerPlaceholder("user", argument -> (name, context) -> Component.text(name))
     *     .create();
     * var result = engine.parse("Hello [user:name]").build("Kai");
     * }
     *
     * @param key the case-insensitive ASCII identifier matching {@code [A-Za-z_][A-Za-z_0-9]*}
     * @param resolver the factory that compiles the placeholder argument into a template
     * @return this builder
     * @throws IllegalArgumentException if the identifier is invalid, already registered, or reserved by
     *                                  {@code context}, {@code dict}, or {@code molang}
     * @throws NullPointerException     if the key or resolver is null
     * @since 1.0.0
     */
    public LexelBuilder<P> registerPlaceholder(String key, PlaceholderResolver<P> resolver) {
        var name = name(key);
        checkPlaceholderName(name);
        placeholders.put(name, Objects.requireNonNull(resolver));
        return this;
    }

    /**
     * Registers a placeholder that supplies a number at render time. Without a pattern,
     * Lexel uses the number's string representation.
     *
     * @param key the case-insensitive ASCII placeholder identifier
     * @param resolver the factory for the numeric callback
     * @return this builder
     * @throws IllegalArgumentException if the identifier is invalid, reserved, or already registered
     * @throws NullPointerException     if the key or resolver is null
     * @since 1.0.1
     */
    public LexelBuilder<P> registerNumericPlaceholder(String key, NumericPlaceholderResolver<P> resolver) {
        var name = name(key);
        checkPlaceholderName(name);
        numericPlaceholders.put(name, Objects.requireNonNull(resolver));
        return this;
    }

    private void checkPlaceholderName(String name) {
        if (BuiltinPlaceholders.isReserved(name)) throw new IllegalArgumentException("Reserved placeholder " + name);
        if (placeholders.containsKey(name) || numericPlaceholders.containsKey(name)) {
            throw new IllegalArgumentException("Duplicate placeholder " + name);
        }
    }

    /**
     * Sets the default non-localized {@link java.text.DecimalFormat} pattern, initially {@link Lexel#DEFAULT_NUMBER_FORMAT}.
     * Definitions, translations, and numeric placeholders can override it. Formatting uses player
     * locale symbols or {@link Locale#ROOT}.
     *
     * @param pattern a DecimalFormat pattern, or {@code null} to disable the engine default
     * @return this builder
     * @throws IllegalArgumentException if the pattern is blank or invalid
     * @since 1.0.1
     */
    public LexelBuilder<P> numberFormat(@Nullable String pattern) {
        numberFormat = pattern == null ? null : new NumberPattern(pattern);
        return this;
    }

    /**
     * Registers a MoLang query evaluated on demand. A matching numeric or boolean context value takes
     * precedence.
     * {@snippet :
     * record User(double health) {}
     * var engine = Lexel.<User>builder()
     *     .registerQuery("health", (player, context) -> player.health())
     *     .create();
     * var result = engine.parse("[molang:math.abs(query.health)]").build(new User(7));
     * }
     *
     * @param key the case-insensitive ASCII identifier matching {@code [A-Za-z_][A-Za-z_0-9]*}
     * @param provider the callback supplying the numeric value at render time
     * @return this builder
     * @throws IllegalArgumentException if the identifier is invalid or already registered
     * @throws NullPointerException     if the key or provider is null
     * @since 1.0.0
     */
    public LexelBuilder<P> registerQuery(String key, QueryProvider<P> provider) {
        if (queries.putIfAbsent(name(key), Objects.requireNonNull(provider)) != null)
            throw new IllegalArgumentException("Duplicate query " + key);
        return this;
    }

    LexelBuilder<P> copy() {
        var copy = new LexelBuilder<P>();
        copy.mini = mini;
        copy.locale = locale;
        copy.dictionary = dictionary.copy();
        copy.numberFormat = numberFormat;
        copy.placeholders.putAll(placeholders);
        copy.numericPlaceholders.putAll(numericPlaceholders);
        copy.queries.putAll(queries);
        return copy;
    }

    /**
     * Creates an immutable engine snapshot and compiles all source-backed dictionary entries against it.
     * {@snippet :
     * var engine = Lexel.<String>builder()
     *     .dictionary(d -> d.put("greeting", "Hello"))
     *     .create();
     * var template = engine.parse("[dict:greeting]");
     * }
     *
     * @return a new engine with the current configuration
     * @throws io.github.toxicity188.lexel.exception.TemplateParseException if a dictionary source has an
     *                                                                      invalid placeholder, an unresolved reference, or exceeds a Lexel limit
     * @since 1.0.0
     */
    public Lexel<P> create() {
        return new Lexel<>(copy());
    }
}
