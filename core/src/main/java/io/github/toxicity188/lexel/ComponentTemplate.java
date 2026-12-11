/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import io.github.toxicity188.lexel.context.Context;
import net.kyori.adventure.text.Component;

/**
 * Renders an Adventure component for a player and caller-owned context. Engine-compiled templates are
 * reusable. Concurrent builds require callbacks and platform access compatible with concurrent use.
 *
 * @param <P> the player type accepted by this template
 * @since 1.0.0
 */
@FunctionalInterface
public interface ComponentTemplate<P> {
    /**
     * Renders using the supplied player and context. For engine-compiled templates, this starts a render
     * operation with its own locale, dictionary stack, and limits. A custom callback that calls this
     * method on an engine-compiled template starts a separate operation.
     * {@snippet :
     * var template = Lexel.<String>builder().create().parse("Score: [context:score]");
     * var result = template.build("Kai", Context.builder().put("score", 7).build());
     * }
     *
     * @param player the current player
     * @param context the input values for this invocation
     * @return the rendered component
     * @throws io.github.toxicity188.lexel.exception.TemplateRenderException  if an engine-owned
     *                                                                        placeholder or dictionary expansion fails
     * @throws io.github.toxicity188.lexel.exception.DictionaryCycleException if an engine-owned render
     *                                                                        encounters an active dictionary reference again
     * @throws net.kyori.adventure.text.minimessage.ParsingException          if the configured MiniMessage rejects
     *                                                                        dynamic markup during rendering
     * @since 1.0.0
     */
    Component build(P player, Context context);

    /**
     * Renders with {@link Context#empty()} and the same render contract as {@link #build(Object,
     * Context)}.
     * {@snippet :
     * var template = Lexel.<String>builder().create().parse("<green>Hello");
     * var result = template.build("Kai");
     * }
     *
     * @param player the current player
     * @return the rendered component
     * @throws io.github.toxicity188.lexel.exception.TemplateRenderException if an engine-owned
     *                                                                       placeholder or dictionary expansion fails
     * @throws net.kyori.adventure.text.minimessage.ParsingException         if the configured MiniMessage rejects
     *                                                                       dynamic markup during rendering
     * @since 1.0.0
     */
    default Component build(P player) {
        return build(player, Context.empty());
    }
}
