/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.velocity;

import com.velocitypowered.api.proxy.Player;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.LexelBuilder;
import net.kyori.adventure.text.Component;

/**
 * Creates Lexel builders for Velocity players. The engine uses the effective player locale for
 * server-side template selection. Call rendering on threads permitted by Velocity and the supplied
 * callbacks.
 *
 * @since 1.0.0
 */
public final class VelocityLexel {
    private VelocityLexel() {}

    /**
     * Starts a Velocity configuration with {@code [player:name]}, {@code [player:uuid]}, {@code
     * [player:server]}, and {@code [player:locale]}. An absent server or effective locale yields empty
     * text for the corresponding placeholder. An absent locale selects default sources.
     * {@snippet :
     * var engine = VelocityLexel.builder().create();
     * var template = engine.parse("Hello [player:name] on [player:server]");
     * }
     *
     * @return a new builder with Velocity defaults
     * @since 1.0.0
     */
    public static LexelBuilder<Player> builder() {
        return Lexel.<Player>builder().localeProvider(Player::getEffectiveLocale)
            .registerPlaceholder("player", key -> switch (key) {
                case "name" -> (p, c) -> Component.text(p.getUsername());
                case "uuid" -> (p, c) -> Component.text(p.getUniqueId().toString());
                case "locale" -> (p, c) -> {
                    var locale = p.getEffectiveLocale();
                    return Component.text(locale == null ? "" : locale.toLanguageTag());
                };
                case "server" -> (p, c) -> Component.text(p.getCurrentServer()
                    .map(server -> server.getServerInfo().getName()).orElse(""));
                default -> throw new IllegalArgumentException("Unknown player field " + key);
            });
    }
}
