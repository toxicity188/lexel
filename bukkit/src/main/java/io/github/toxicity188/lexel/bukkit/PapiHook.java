/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.bukkit;

import io.github.toxicity188.lexel.LexelBuilder;
import me.clip.placeholderapi.PAPIComponents;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

import java.util.function.BiFunction;

/**
 * Links PlaceholderAPI after the platform builder checks plugin availability.
 *
 * @since 1.0.0
 */
final class PapiHook {
    /**
     * Registers a resolver that sends percent-delimited identifiers to PlaceholderAPI and inserts the
     * returned Adventure component.
     *
     * @param builder the Paper builder receiving the resolver
     * @throws IllegalArgumentException if the {@code papi} key is already reserved
     * @since 1.0.0
     */
    static void register(LexelBuilder<Player> builder) {
        // Link the optional API during registration so the builder can handle an unavailable hook.
        BiFunction<Player, Component, Component> replace = PAPIComponents::setPlaceholders;
        builder.registerPlaceholder("papi", key -> {
            var placeholder = Component.text("%" + key + "%");
            return (player, _) -> replace.apply(player, placeholder);
        });
    }
}
