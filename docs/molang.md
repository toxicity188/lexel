# MoLang

Use `[molang:expression]` in visible MiniMessage text. MochaFloats parses the expression during compilation. Each render evaluates it with a fresh interpreter and query binding.

```java
record PlayerStats(double health) {}

var engine = Lexel.<PlayerStats>builder()
    .registerQuery("health", (player, context) -> player.health())
    .create();

var template = engine.parse("Health: [molang:math.abs(q.health)]");
var player = new PlayerStats(-4.5);
var base = template.build(player); // Health: 4.5
var override = template.build(player, Context.builder().put("Health", 10).build());
// Health: 10
```

## Query resolution

`q` and `query` share a binding. Lexel checks the exact context key, then tries a case-insensitive match. Multiple case-insensitive matches without an exact match fail as ambiguous. Numbers override registered providers. Booleans become `1` or `0`. A nonnumeric value falls through to the registered provider. An unresolved numeric query fails during rendering.

`QueryProvider<P>.evaluate(player, context)` returns a `double`. Providers run on lookup, so unused providers stay idle. Query registration names are case-insensitive and duplicate registrations fail.

## Limits and output

- Source must be nonblank, at most 256 Java string characters and scalar. An opening square bracket is rejected during compilation, including array access such as `q.values[0]`.
- The interpreter uses an evaluation limit of 4,096. Variables and temporaries are isolated per evaluation. Budget violations and non-finite queries or results fail during rendering.
- Results use finite float precision. Without a pattern, output uses locale-independent decimal text, such as `10`, `0` for negative zero and `4.5`. The default pattern is `#,##0.##`. A [number format](number-format.md) can set different rounding, including for an individual expression.
