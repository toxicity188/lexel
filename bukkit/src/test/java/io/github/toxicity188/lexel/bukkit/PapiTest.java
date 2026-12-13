/*
 * This source file is part of Lexel.
 * Copyright (c) 2026 toxicity188
 * SPDX-License-Identifier: MIT
 * See LICENSE.md for the full license text.
 */

package io.github.toxicity188.lexel.bukkit;

import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.exception.TemplateParseException;
import me.clip.placeholderapi.PAPIComponents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PapiTest {
    @Test
    void insertsExpansionComponentWithStyleAndLiteralText() {
        var player = mock(Player.class);
        var expansion = Component.text("<red>Kai", NamedTextColor.AQUA);
        try (var bukkit = mockStatic(Bukkit.class); var papi = mockStatic(PAPIComponents.class)) {
            var plugins = mock(PluginManager.class);
            bukkit.when(Bukkit::getPluginManager).thenReturn(plugins);
            when(plugins.isPluginEnabled("PlaceholderAPI")).thenReturn(true);
            papi.when(() -> PAPIComponents.setPlaceholders(player, Component.text("%player_name%")))
                .thenReturn(expansion);
            var engine = BukkitLexel.builder().placeholderAPI().create();
            assertEquals(expansion, engine.parse("[papi:player_name]").build(player).compact());
            var builder = Lexel.<Player>builder();
            assertSame(builder, BukkitLexel.registerPlaceholderAPI(builder));
            assertThrows(IllegalArgumentException.class, () -> BukkitLexel.registerPlaceholderAPI(builder));
            var standalone = builder.create();
            assertThrows(TemplateParseException.class, () -> standalone.parse("[player:name]"));
            assertEquals(expansion, standalone.parse("[papi:player_name]").build(player).compact());
        }
    }
}
