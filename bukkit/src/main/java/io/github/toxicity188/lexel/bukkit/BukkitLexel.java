/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.bukkit;

import io.github.toxicity188.lexel.LexelBuilder;
import io.github.toxicity188.lexel.placeholder.NumericPlaceholderResolver;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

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
     * Configures a Paper engine while preserving access to the optional PlaceholderAPI hook in fluent
     * chains.
     *
     * @since 1.0.0
     */
    public static final class Builder extends LexelBuilder<Player> {
        private Builder() {
            localeProvider(Player::locale);
            registerQuery("player_health", (p, _) -> p.getHealth());
            registerQuery("player_level", (p, _) -> p.getLevel());
            registerPlaceholder("player", key -> switch (key) {
                case "name" -> (p, _) -> Component.text(p.getName());
                case "display_name" -> (p, _) -> p.displayName();
                case "uuid" -> (p, _) -> Component.text(p.getUniqueId().toString());
                case "world" -> (p, _) -> Component.text(p.getWorld().getName());
                default -> throw new IllegalArgumentException("Unknown player field " + key);
            });
        }

        /**
         * Sets the MiniMessage instance while preserving the Paper builder type.
         * {@snippet :
         * var engine = BukkitLexel.builder()
         *     .miniMessage(MiniMessage.miniMessage())
         *     .create();
         * }
         *
         * @param instance the MiniMessage instance used to deserialize templates
         * @return this Paper builder
         * @throws NullPointerException if the instance is null
         * @since 1.0.0
         */
        @Override
        public Builder miniMessage(net.kyori.adventure.text.minimessage.MiniMessage instance) {
            super.miniMessage(instance);
            return this;
        }

        /**
         * Overrides the locale provider used for Paper players.
         * {@snippet :
         * var engine = BukkitLexel.builder()
         *     .localeProvider(player -> Locale.KOREA)
         *     .create();
         * }
         *
         * @param provider the provider called once per top-level render
         * @return this Paper builder
         * @throws NullPointerException if the provider is null
         * @since 1.0.0
         */
        @Override
        public Builder localeProvider(io.github.toxicity188.lexel.localization.LocaleProvider<Player> provider) {
            super.localeProvider(provider);
            return this;
        }

        /**
         * Registers another placeholder factory alongside the Paper defaults.
         * {@snippet :
         * var engine = BukkitLexel.builder()
         *     .registerPlaceholder("user", argument -> (player, context) -> Component.text(player.getName()))
         *     .create();
         * }
         *
         * @param key the case-insensitive ASCII placeholder identifier
         * @param resolver the factory that compiles each placeholder occurrence
         * @return this Paper builder
         * @throws IllegalArgumentException if the identifier is invalid, reserved, or already registered
         * @throws NullPointerException     if the key or resolver is null
         * @since 1.0.0
         */
        @Override
        public Builder registerPlaceholder(String key, io.github.toxicity188.lexel.placeholder.PlaceholderResolver<Player> resolver) {
            super.registerPlaceholder(key, resolver);
            return this;
        }

        /**
         * {@inheritDoc}
         * @since 1.0.1
         */
        @Override
        public Builder numberFormat(@Nullable String pattern) {
            super.numberFormat(pattern);
            return this;
        }

        /**
         * {@inheritDoc}
         * @since 1.0.1
         */
        @Override
        public Builder registerNumericPlaceholder(
            String key,
            NumericPlaceholderResolver<Player> resolver
        ) {
            super.registerNumericPlaceholder(key, resolver);
            return this;
        }

        /**
         * Registers another MoLang query alongside the Paper defaults.
         * {@snippet :
         * var engine = BukkitLexel.builder()
         *     .registerQuery("health", (player, context) -> player.getHealth())
         *     .create();
         * }
         *
         * @param key the case-insensitive ASCII query identifier
         * @param provider the numeric callback evaluated on demand
         * @return this Paper builder
         * @throws IllegalArgumentException if the identifier is invalid or already registered
         * @throws NullPointerException     if the key or provider is null
         * @since 1.0.0
         */
        @Override
        public Builder registerQuery(String key, io.github.toxicity188.lexel.molang.QueryProvider<Player> provider) {
            super.registerQuery(key, provider);
            return this;
        }

        /**
         * Applies another dictionary contribution to the Paper builder.
         * {@snippet :
         * var engine = BukkitLexel.builder()
         *     .dictionary(d -> d.put("welcome", "Hello [player:display_name]"))
         *     .create();
         * }
         *
         * @param configure the callback that adds or removes dictionary entries
         * @return this Paper builder
         * @throws IllegalArgumentException if the contribution adds a duplicate key
         * @throws NullPointerException     if the callback is null
         * @since 1.0.0
         */
        @Override
        public Builder dictionary(java.util.function.Consumer<io.github.toxicity188.lexel.dictionary.DictionaryBuilder<Player>> configure) {
            super.dictionary(configure);
            return this;
        }

        /**
         * Registers {@code [papi:identifier]} when PlaceholderAPI is installed and enabled. The hook resolves
         * {@code %identifier%} for the current player and inserts the returned Adventure component. If the hook is
         * unavailable, the builder logs a warning and {@code papi} remains unregistered.
         * {@snippet :
         * var engine = BukkitLexel.builder().placeholderAPI().create();
         * var template = engine.parse("Hello [papi:player_name]"); // Requires the enabled hook.
         * }
         *
         * @return this builder
         * @throws IllegalArgumentException if a resolver for {@code papi} is already registered
         * @since 1.0.0
         */
        public Builder placeholderAPI() {
            try {
                if (!org.bukkit.Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI"))
                    throw new IllegalStateException("Plugin is disabled or absent");
                PapiHook.register(this);
            } catch (LinkageError | IllegalStateException ex) {
                System.getLogger(BukkitLexel.class.getName()).log(System.Logger.Level.WARNING, "PlaceholderAPI unavailable", ex);
            }
            return this;
        }
    }
}
