/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.velocity;

import com.velocitypowered.api.proxy.Player;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VelocityTest {
    @Test
    void disconnectedPlayer() {
        Player player = mock(Player.class);
        when(player.getUsername()).thenReturn("Kai");
        var engine = VelocityLexel.builder().create();
        assertEquals(Component.text("Kai"), engine.parse("[player:name]").build(player).compact());
        assertEquals(Component.empty(), engine.parse("[player:server][player:locale]").build(player).compact());
    }
}
