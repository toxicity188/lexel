/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.config;

import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Holds the template source for one locale. Each translation is compiled with the same rules as the
 * default source.
 *
 * @param value the translated MiniMessage and bracket placeholder source, which may be empty
 * @param numberFormat the DecimalFormat pattern, or {@code null} to inherit
 * @since 1.0.0
 */
public record LocalizedDefinition(String value, @Nullable String numberFormat) {
    /**
     * Creates a translation with an optional number format.
     *
     * @param value the translated source, which may be empty
     * @param numberFormat the optional DecimalFormat pattern, validated at template compilation
     * @throws NullPointerException if the translated source is null
     * @since 1.0.1
     */
    public LocalizedDefinition {
        Objects.requireNonNull(value);
    }

    /**
     * Creates a translation from the supplied source.
     * {@snippet :
     * var translation = new LocalizedDefinition("안녕하세요");
     * var definition = new ComponentDefinition("Hello", Map.of("ko_kr", translation));
     * }
     *
     * @param value the translated source, which may be empty
     * @throws NullPointerException if the translated source is null
     * @since 1.0.0
     */
    public LocalizedDefinition(String value) {
        this(value, null);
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
