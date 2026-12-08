# molang

`[molang:math.abs(query.health)]` evaluates a prepared MochaFloats expression. Register `builder.registerQuery("health", (player, context) -> player.health())`. Numeric and boolean context entries take precedence. Query providers run on lookup. Each evaluation creates a standard interpreter, with a 4096 evaluation limit and 256-character source limit. Arrays are unsupported. Results use finite float precision and locale-independent decimal text.
