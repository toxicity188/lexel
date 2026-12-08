package io.github.toxicity188.lexel.bukkit;

import me.clip.placeholderapi.PlaceholderAPI;
import io.github.toxicity188.lexel.LexelBuilder;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Links PlaceholderAPI after the platform builder checks plugin availability.
 *
 * @since 1.0.0
 */
final class PapiHook {
    /**
     * Registers a resolver that sends percent-delimited identifiers to PlaceholderAPI and inserts the
     * response as text.
     *
     * @param builder the Paper builder receiving the resolver
     * @throws IllegalArgumentException if the {@code papi} key is already reserved
     * @since 1.0.0
     */
    static void register(LexelBuilder<Player> builder) {
        builder.registerPlaceholder("papi", key -> (player, _) ->
            Component.text(PlaceholderAPI.setPlaceholders(player, "%" + key + "%")));
    }
}
