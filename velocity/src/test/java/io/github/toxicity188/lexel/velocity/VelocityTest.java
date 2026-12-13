/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.velocity;

import com.velocitypowered.api.proxy.Player;
import io.github.toxicity188.lexel.Lexel;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VelocityTest {
    @Test
    void registersVelocityOnAnExistingBuilder() {
        var player = mock(Player.class);
        when(player.getUsername()).thenReturn("Kai");
        when(player.getEffectiveLocale()).thenReturn(Locale.GERMANY);
        var builder = Lexel.<Player>builder().registerQuery("score", (p, context) -> 2.5);
        assertSame(builder, VelocityLexel.register(builder));
        var template = builder.create().parse("[player:name] [player:locale] [molang:q.score]");
        assertEquals(Component.text("Kai de-DE 2,5"), template.build(player).compact());
        builder.localeProvider(p -> Locale.US);
        assertThrows(IllegalArgumentException.class, () -> VelocityLexel.register(builder));
        assertEquals(Component.text("2.5"), builder.create().parse("[molang:q.score]").build(player).compact());
    }

    @Test
    void disconnectedPlayer() {
        Player player = mock(Player.class);
        when(player.getUsername()).thenReturn("Kai");
        var engine = VelocityLexel.builder().create();
        assertEquals(Component.text("Kai"), engine.parse("[player:name]").build(player).compact());
        assertEquals(Component.empty(), engine.parse("[player:server][player:locale]").build(player).compact());
    }
}
