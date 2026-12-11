/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.bukkit;

import io.github.toxicity188.lexel.exception.TemplateParseException;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class BukkitTest {
    @Test
    void absentPlaceholderApi() {
        try (var bukkit = mockStatic(Bukkit.class)) {
            bukkit.when(Bukkit::getPluginManager).thenReturn(mock(PluginManager.class));
            var engine = BukkitLexel.builder().placeholderAPI().create();
            Player player = mock(Player.class);
            when(player.getName()).thenReturn("Kai");
            assertEquals(Component.text("Kai"), engine.parse("[player:name]").build(player).compact());
            assertThrows(TemplateParseException.class, () -> engine.parse("[papi:player_name]"));
        }
    }
}
