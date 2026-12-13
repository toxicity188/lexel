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
Context withoutScore = context.without("score");
Context next = context.with("score", 8);
Context round = next.merge(Context.of("score", 9)); // score is 9
```

- Keys are case-sensitive. Null keys and values are rejected. Use `remove(key)` to represent absence.
- `contains(key)` checks presence. `get(key)` returns the stored object or `null`. `get(key, type)` returns `null` for absence and throws `ClassCastException` when a present value has an incompatible type.
- `[context:key]` accepts strings, characters, numbers, booleans and Adventure `ComponentLike` values. Callbacks can read arbitrary objects such as `Match`. Missing keys and unsupported values cause render failures.
- Use `Context.of(key, value)` for one mapping or `Context.of(map)` for a snapshot. A builder accepts `putAll(map)` and `putAll(context)`. Later values replace earlier ones. A null entry rejects the whole batch.
- `with`, `without` and `merge` leave both inputs unchanged. The right-hand context wins on matching keys. Use `toBuilder()` for several changes in one pass. The original context in this example keeps its score of `7`.
- `size()` counts mappings and `isEmpty()` checks for none. Equality and hash codes use the mappings and their values' own equality rules. Mutable values can change the hash code.
- [MoLang queries](molang.md) also support case-insensitive lookup of context numbers and booleans.

A [number format](number-format.md) applies to `Number` values when Lexel inserts them into the template. The original value remains available to callbacks and MoLang.
