/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.placeholder;

import io.github.toxicity188.lexel.context.Context;

import java.util.function.BiFunction;

/**
 * Compiles custom placeholders that supply numbers for the active render format.
 *
 * @param <P> the player type
 * @see PlaceholderResolver
 * @since 1.0.1
 */
@FunctionalInterface
public interface NumericPlaceholderResolver<P> {
    /**
     * Compiles one placeholder occurrence.
     *
     * @param argument the placeholder argument
     * @return a non-null callback that returns a non-null number for the player and context
     * @since 1.0.1
     */
    BiFunction<P, Context, ? extends Number> compile(String argument);
}
