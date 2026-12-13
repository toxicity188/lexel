/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel;

import io.github.toxicity188.lexel.context.Context;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.ComponentLike;

import java.util.Objects;
import java.util.function.Function;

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
     * Converts the supplied value once and reuses the resulting component on every build.
     *
     * @param <P> the player type
     * @param value the constant component or builder
     * @return a template that returns the same component for every player and context
     * @throws NullPointerException if the value or its component is null
     * @since 1.1.0
     */
    static <P> ComponentTemplate<P> constant(ComponentLike value) {
        var component = Objects.requireNonNull(value.asComponent());
        return (player, context) -> {
            Objects.requireNonNull(player);
            Objects.requireNonNull(context);
            return component;
        };
    }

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

    /**
     * Transforms the component once per build. The transformation must return a non-null component.
     * Exceptions from either step propagate to the caller.
     *
     * @param mapper the transformation to run after rendering
     * @return a lazy template that applies the transformation
     * @throws NullPointerException if the mapper is null
     * @since 1.1.0
     */
    default ComponentTemplate<P> map(Function<? super Component, ? extends Component> mapper) {
        Objects.requireNonNull(mapper);
        return (player, context) -> Objects.requireNonNull(mapper.apply(build(player, context)));
    }

    /**
     * Builds both templates from left to right with the same player and context. Each engine template
     * starts its own render operation. Adventure appends the second result as a child of the first.
     *
     * @param suffix the template to render second
     * @return the combined template without automatic compaction
     * @throws NullPointerException if the suffix is null
     * @since 1.1.0
     */
    default ComponentTemplate<P> append(ComponentTemplate<? super P> suffix) {
        Objects.requireNonNull(suffix);
        return (player, context) -> build(player, context).append(suffix.build(player, context));
    }

    /**
     * Appends a fixed component as a child after every build.
     *
     * @param suffix the component to capture now
     * @return the combined template without automatic compaction
     * @throws NullPointerException if the suffix or its component is null
     * @since 1.1.0
     */
    default ComponentTemplate<P> append(ComponentLike suffix) {
        return append(constant(suffix));
    }

    /**
     * Applies Adventure's {@link Component#compact()} to the result of each build.
     *
     * @return a template that compacts its output
     * @since 1.1.0
     */
    default ComponentTemplate<P> compact() {
        return map(Component::compact);
    }
}
