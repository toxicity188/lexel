# Context

A `Context` holds inputs for one render. `Context.builder()` returns a mutable builder with `put(key, value)`, `remove(key)` and `build()`. Built contexts expose an unmodifiable, shallow snapshot through `values()`. Stored objects remain caller-owned.

```java
// Use the Lexel, Context and Component imports from the component template guide.
record Match(String arena) {}

Context context = Context.builder()
    .put("score", 7)
    .put("label", Component.text("Final"))
    .put("match", new Match("North"))
    .build();

var engine = Lexel.<String>builder()
    .registerPlaceholder("arena", argument -> (player, current) -> {
        Match match = current.get("match", Match.class);
        if (match == null) {
            throw new IllegalArgumentException("Missing match");
        }
        return Component.text(match.arena());
    })
    .create();

var message = engine.parse("[context:label]: [arena:] ([context:score])");
Component result = message.build("Kai", context); // Final: North (7)
Context withoutScore = context.toBuilder().remove("score").build();
```

- Keys are case-sensitive. Null keys and values are rejected. Use `remove(key)` to represent absence.
- `contains(key)` checks presence. `get(key)` returns the stored object or `null`. `get(key, type)` returns `null` for absence and throws `ClassCastException` when a present value has an incompatible type.
- `[context:key]` accepts strings, characters, numbers, booleans and Adventure `ComponentLike` values. Callbacks can read arbitrary objects such as `Match`. Missing keys and unsupported values cause render failures.
- `toBuilder()` copies mappings into an independent builder. The original context in this example keeps its score of `7`.
- [MoLang queries](molang.md) also support case-insensitive lookup of context numbers and booleans.

A [number format](number-format.md) applies to `Number` values when Lexel inserts them into the template. The original value remains available to callbacks and MoLang.
