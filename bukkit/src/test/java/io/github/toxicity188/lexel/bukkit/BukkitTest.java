/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.bukkit;

import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.exception.TemplateParseException;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BukkitTest {
    @Test
    void registersPaperDefaultsOnAnExistingBuilder() {
        var player = mock(Player.class);
        when(player.locale()).thenReturn(Locale.GERMANY);
        when(player.getName()).thenReturn("Kai");
        when(player.getHealth()).thenReturn(12.5);
        when(player.getLevel()).thenReturn(7);
        var builder = Lexel.<Player>builder().dictionary(d -> d.put("prefix", "[player:name]"));
        assertSame(builder, BukkitLexel.register(builder));
        var template = builder.create().parse("[dict:prefix] [molang:q.player_health] [molang:q.player_level]");
        assertEquals(Component.text("Kai 12,5 7"), template.build(player).compact());
        assertThrows(IllegalArgumentException.class, () -> BukkitLexel.register(builder));
    }

    @Test
    void queryConflictLeavesLocaleAndRegistrationsUnchanged() {
        var builder = Lexel.<Player>builder()
            .localeProvider(_ -> Locale.GERMANY)
            .registerQuery("PLAYER_LEVEL", (_, _) -> 1.5);
        assertThrows(IllegalArgumentException.class, () -> BukkitLexel.register(builder));
        var engine = builder.registerQuery("player_health", (_, _) -> 0).create();
        assertThrows(TemplateParseException.class, () -> engine.parse("[player:name]"));
        assertEquals(Component.text("1,5"), engine.parse("[molang:q.player_level]").build(mock(Player.class)).compact());
    }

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
