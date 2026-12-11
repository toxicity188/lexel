/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.placeholder;

import io.github.toxicity188.lexel.ComponentTemplate;

/**
 * Compiles the argument of a bracket placeholder into a reusable render callback. Callback results
 * enter MiniMessage as Adventure components.
 *
 * @param <P> the player type accepted by the resulting template
 * @since 1.0.0
 */
@FunctionalInterface
public interface PlaceholderResolver<P> {
    /**
     * Compiles one placeholder occurrence. The argument is the portion after the first colon, with
     * escaped square brackets decoded. The returned callback receives the current invocation's player and
     * context.
     * {@snippet :
     * PlaceholderResolver<String> user = argument -> (name, context) -> Component.text(name);
     * var engine = Lexel.<String>builder().registerPlaceholder("user", user).create();
     * var result = engine.parse("Hello [user:name]").build("Kai");
     * }
     *
     * @param argument the placeholder argument, which can contain nested brackets or colons
     * @return the reusable template for this occurrence
     * @since 1.0.0
     */
    ComponentTemplate<P> compile(String argument);
}
