/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.placeholder;

import java.util.Locale;
import java.util.Set;

/**
 * Identifiers reserved for Lexel's built-in placeholders.
 *
 * @since 1.0.1
 */
public final class BuiltinPlaceholders {
    /**
     * The identifier for dictionary references.
     * @since 1.0.1
     */
    public static final String DICTIONARY = "dict";

    /**
     * The identifier for context values.
     * @since 1.0.1
     */
    public static final String CONTEXT = "context";

    /**
     * The identifier for MoLang expressions.
     * @since 1.0.1
     */
    public static final String MOLANG = "molang";

    private static final Set<String> RESERVED = Set.of(DICTIONARY, CONTEXT, MOLANG);

    private BuiltinPlaceholders() {
    }

    /**
     * Checks whether Lexel reserves an identifier, ignoring case.
     *
     * @param name the identifier to check
     * @return whether the identifier belongs to a built-in placeholder
     * @throws NullPointerException if the identifier is null
     * @since 1.0.1
     */
    public static boolean isReserved(String name) {
        return RESERVED.contains(name.toLowerCase(Locale.ROOT));
    }
}
