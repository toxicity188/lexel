/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.config;

import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Holds the default template source and its localized alternatives. Locale tags are canonicalized
 * when the definition is created. Rendering selects an exact tag, then the language alone, then the
 * default source.
 *
 * @param value the default MiniMessage and bracket placeholder source, which may be empty
 * @param lang the unmodifiable translations in input order, keyed by canonical language tag
 * @param numberFormat the DecimalFormat pattern, or {@code null} to inherit
 * @since 1.0.0
 */
public record ComponentDefinition(
    String value,
    Map<String, LocalizedDefinition> lang,
    @Nullable String numberFormat
) {
    /**
     * Creates a definition and copies its translations. Underscores are accepted as language-tag
     * separators, so {@code ko_kr} and {@code ko-KR} identify the same locale.
     * {@snippet :
     * var definition = new ComponentDefinition("Hello", Map.of(
     *     "ko_kr", new LocalizedDefinition("안녕하세요")));
     * }
     *
     * @param value the default source, which may be empty
     * @param lang the translations to copy, or {@code null} for an empty map
     * @param numberFormat the optional DecimalFormat pattern, validated at template compilation
     * @throws NullPointerException               if the default source, a locale tag, or a translation is null
     * @throws java.util.IllformedLocaleException if a locale tag is ill-formed
     * @throws IllegalArgumentException           if two locale tags normalize to the same tag
     * @since 1.0.1
     */
    public ComponentDefinition(
        String value,
        @Nullable Map<String, LocalizedDefinition> lang,
        @Nullable String numberFormat
    ) {
        Objects.requireNonNull(value);
        var normalized = new LinkedHashMap<String, LocalizedDefinition>();
        if (lang != null) lang.forEach((key, translation) -> {
            var tag = new Locale.Builder().setLanguageTag(key.replace('_', '-')).build().toLanguageTag();
            if (normalized.putIfAbsent(tag, Objects.requireNonNull(translation)) != null)
                throw new IllegalArgumentException("Duplicate locale " + tag);
        });
        this.value = value;
        this.lang = Collections.unmodifiableMap(normalized);
        this.numberFormat = numberFormat;
    }

    /**
     * Creates a definition with translations that inherits the active number format.
     *
     * @param value the default source, which may be empty
     * @param lang the translations to copy, or {@code null} for an empty map
     * @since 1.0.0
     */
    public ComponentDefinition(String value, @Nullable Map<String, LocalizedDefinition> lang) {
        this(value, lang, null);
    }

    /**
     * Creates a definition containing only the default source.
     * {@snippet :
     * var definition = new ComponentDefinition("[dict:greeting] [context:name]");
     * }
     *
     * @param value the default source, which may be empty
     * @throws NullPointerException if the default source is null
     * @since 1.0.0
     */
    public ComponentDefinition(String value) {
        this(value, Map.of());
    }

    /**
     * Returns the number format override for this source.
     *
     * @return the DecimalFormat pattern, or {@code null} to inherit
     * @since 1.0.1
     */
    @Override
    public @Nullable String numberFormat() {
        return numberFormat;
    }
}
