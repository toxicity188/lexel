/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.bukkit;

import io.github.toxicity188.lexel.LexelBuilder;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Map;
import java.util.Objects;

/**
 * Creates Lexel builders for Paper players. The defaults use the player's locale and expose platform
 * data during rendering. Call configuration and rendering methods on threads permitted by Paper and
 * any installed hooks.
 *
 * @since 1.0.0
 */
public final class BukkitLexel {
    private BukkitLexel() {}

    /**
     * Starts a Paper configuration with {@code [player:name]}, {@code [player:display_name]}, {@code
     * [player:uuid]}, and {@code [player:world]}. The {@code player_health} and {@code player_level}
     * queries read current player state.
     * {@snippet :
     * var engine = BukkitLexel.builder().create();
     * var template = engine.parse("Hello [player:display_name]");
     * }
     *
     * @return a new builder with Paper defaults
     * @since 1.0.0
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Adds the Paper placeholders and queries to an existing builder and sets the player locale
     * provider. Set a custom locale provider afterwards to override it. A conflict leaves the
     * builder unchanged.
     *
     * @param builder the builder to configure
     * @return the supplied builder
     * @throws IllegalArgumentException if a platform name is already registered
     * @throws NullPointerException if the builder is null
     * @since 1.1.0
     */
    public static LexelBuilder<Player> register(LexelBuilder<Player> builder) {
        return builder.registerAll(
            Map.of("player", key -> switch (key) {
                case "name" -> (player, _) -> Component.text(player.getName());
                case "display_name" -> (player, _) -> player.displayName();
                case "uuid" -> (player, _) -> Component.text(player.getUniqueId().toString());
                case "world" -> (player, _) -> Component.text(player.getWorld().getName());
                default -> throw new IllegalArgumentException("Unknown player field " + key);
            }),
            Map.of(),
            Map.of(
                "player_health", (player, _) -> player.getHealth(),
                "player_level", (player, _) -> player.getLevel()
            )
        ).localeProvider(Player::locale);
    }

    /**
     * Registers only the optional {@code [papi:identifier]} hook. The hook inserts the component
     * returned for {@code %identifier%}. An unavailable hook logs a warning and leaves the builder
     * unchanged. Call this after enabling PlaceholderAPI.
     *
     * @param builder the builder to configure
     * @return the supplied builder
     * @throws IllegalArgumentException if the hook is available and {@code papi} is already registered
     * @throws NullPointerException if the builder is null
     * @since 1.1.0
     */
    public static LexelBuilder<Player> registerPlaceholderAPI(LexelBuilder<Player> builder) {
        Objects.requireNonNull(builder);
        try {
            if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
                throw new IllegalStateException("Plugin is disabled or absent");
            }
            PapiHook.register(builder);
        } catch (LinkageError | IllegalStateException failure) {
            System.getLogger(BukkitLexel.class.getName())
                .log(System.Logger.Level.WARNING, "PlaceholderAPI unavailable", failure);
        }
        return builder;
    }

    /**
     * Provides the shorthand {@code BukkitLexel.builder().placeholderAPI()}.
     *
     * @since 1.0.0
     */
    public static final class Builder extends LexelBuilder<Player> {
        private Builder() {
            register(this);
        }

        /**
         * Enables the optional hook through {@link BukkitLexel#registerPlaceholderAPI}.
         *
         * @return this builder
         * @throws IllegalArgumentException if the available hook conflicts with an existing placeholder
         * @since 1.0.0
         */
        public Builder placeholderAPI() {
            registerPlaceholderAPI(this);
            return this;
        }
    }
}
