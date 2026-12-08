# Platform adapters

The platform builders pre-register a locale provider and player placeholders. Add custom placeholders, queries or dictionary entries on the same builder before calling `create()`. Compile templates at setup and build them on threads permitted by the platform. Your application sends or stores the components.

## Paper

Use `lexel-bukkit` on Paper 26.3 with Java 25. The builder uses `Player.locale()`, and `display_name` inserts Paper's Adventure component.

```java
import io.github.toxicity188.lexel.bukkit.BukkitLexel;
import io.github.toxicity188.lexel.ComponentTemplate;
import org.bukkit.entity.Player;

var engine = BukkitLexel.builder().create();
ComponentTemplate<Player> status = engine.parse(
    "[player:display_name] in [player:world] (HP: [molang:q.player_health])");
// At render time, call status.build(player) with the current Bukkit player.
```

| Built-in | Value |
| --- | --- |
| `[player:name]` | Account name |
| `[player:display_name]` | Adventure display name |
| `[player:uuid]` | Player UUID as text |
| `[player:world]` | World name |
| `q.player_health`, `q.player_level` | Health and experience level |

### PlaceholderAPI

Enable the hook with `BukkitLexel.builder().placeholderAPI().create()` after PlaceholderAPI is installed and enabled. A source such as `Hello, [papi:player_name]!` passes `%player_name%` to PlaceholderAPI 2.12.3 through `PAPIComponents`. Lexel inserts the returned component directly, preserving styles. Text expansions remain literal.

If the plugin is unavailable, enabling the hook logs a warning and leaves `papi` unregistered. Sources that use `[papi:...]` then fail with an unknown placeholder error during compilation.

## Velocity

Use `lexel-velocity` with the Velocity 3.5.0-SNAPSHOT API targeted by the build. `VelocityLexel.builder()` returns a `LexelBuilder<com.velocitypowered.api.proxy.Player>`.

```java
import io.github.toxicity188.lexel.velocity.VelocityLexel;

var engine = VelocityLexel.builder().create();
var proxyStatus = engine.parse("[player:name] ([player:locale])");
var server = engine.parse("[player:server]");
// At render time, use proxyStatus.build(player) or server.build(player).
```

| Built-in | Value |
| --- | --- |
| `[player:name]` | Username |
| `[player:uuid]` | Player UUID as text |
| `[player:server]` | Current server name or empty text while disconnected |
| `[player:locale]` | Effective locale's language tag or empty text when absent |

An absent effective locale selects default sources. Register any proxy-specific numeric query your templates need.
