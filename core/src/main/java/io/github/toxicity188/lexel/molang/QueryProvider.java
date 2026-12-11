/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.molang;

import io.github.toxicity188.lexel.context.Context;

/**
 * Supplies a numeric value when MoLang looks up a registered query. The {@code q} and {@code query}
 * bindings share the same registrations.
 *
 * @param <P> the player type supplied by the engine
 * @since 1.0.0
 */
@FunctionalInterface
public interface QueryProvider<P> {
    /**
     * Computes a query value from the current invocation. The engine calls this provider on demand when
     * the context supplies no matching numeric or boolean value.
     * {@snippet :
     * record User(double health) {}
     * var engine = Lexel.<User>builder().registerQuery("health", (player, context) -> player.health()).create();
     * var result = engine.parse("[molang:math.abs(query.health)]").build(new User(7));
     * }
     *
     * @param player the current player
     * @param context the original context for this render
     * @return a numeric result representable as a finite {@code float}
     * @since 1.0.0
     */
    double evaluate(P player, Context context);
}
