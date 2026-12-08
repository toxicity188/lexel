package io.github.toxicity188.lexel.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import me.clip.placeholderapi.PlaceholderAPI;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class PapiTest {
    @Test void insertsExpansionAsPlainText() {
        var player = mock(Player.class);
        try (var bukkit = mockStatic(Bukkit.class); var papi = mockStatic(PlaceholderAPI.class)) {
            var plugins = mock(PluginManager.class);
            bukkit.when(Bukkit::getPluginManager).thenReturn(plugins);
            when(plugins.isPluginEnabled("PlaceholderAPI")).thenReturn(true);
            papi.when(() -> PlaceholderAPI.setPlaceholders(player,"%player_name%")).thenReturn("<red>Kai");
            var engine = BukkitLexel.builder().placeholderAPI().create();
            assertEquals(Component.text("<red>Kai"),engine.parse("[papi:player_name]").build(player).compact());
        }
    }
}
