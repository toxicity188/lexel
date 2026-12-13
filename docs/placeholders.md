# Placeholders

Write `[type:argument]` in visible MiniMessage text. The first colon ends the kind. Kinds are case-insensitive, and registration names match `[A-Za-z_][A-Za-z_0-9]*`.

| Source text | Interpretation |
| --- | --- |
| `[Server]` | Literal text. |
| `[CONTEXT:Score]` | Looks up the exact context key `Score`. |
| `[echo:zone:north]` | Passes `zone:north` to the resolver. |
| `[echo:q.values[0]]` | Passes the nested brackets as argument text. |
| `[echo:'a]b']` | Passes `'a]b'` with its quotes. |
| `[echo:a\]b]` | Passes `a]b`. |
| `\[context:score]` | Displays the literal text `[context:score]`. |

The table shows raw template text. In a Java string literal, write a backslash as `\\`. In a YAML single-quoted scalar, write a backslash directly.

```java
var engine = Lexel.<String>builder()
    .registerPlaceholder("echo", argument -> ComponentTemplate.constant(Component.text(argument)))
    .create();

var template = engine.parse("<bold>[echo:zone:north]</bold>");
var result = template.build("Kai"); // Bold text "zone:north"
```

`PlaceholderResolver<P>.compile(String argument)` runs once per occurrence when the source compiles. Validate argument syntax there. The returned template runs on each render with the current recipient and context. Nested brackets remain argument text. Output enters the message as a component.

`context`, `dict` and `molang` are reserved. Duplicate registrations, including case variants, are rejected. Unknown kinds, unclosed placeholders and bracket nesting beyond 64 levels fail during compilation.

## Register a group

```java
var builder = Lexel.<Integer>builder()
    .registerPlaceholders(Map.of("label", key -> ComponentTemplate.constant(Component.text(key))))
    .registerNumericPlaceholders(Map.of("score", key -> (player, context) -> player))
    .registerQueries(Map.of("score", (player, context) -> player));
var result = builder.create().parse("[label:Score] [score:] [molang:q.score]").build(7);
```

Each call validates the entire map before changing the builder. For one atomic change across all three maps, use `registerAll(placeholders, numericPlaceholders, queries)`. Component and numeric placeholder names share a namespace. Queries have their own namespace. Invalid identifiers, reserved placeholder names, null entries and duplicates within a group or against earlier registrations reject the whole call. Case variants count as duplicates.

The builder copies registrations and retains the callbacks. Mutating the input map later has no effect. Keep builder changes on one thread.

## MiniMessage positions

`<bold>[context:name]</bold>` puts a placeholder inside styled text. `<hover:show_text:'Static help'>[context:name]</hover>` works with a static tooltip. `<hover:show_text:'[context:name]'>Help</hover>` fails during compilation. Bracket placeholders in MiniMessage tag arguments, including hover text and click commands, are unsupported. Standard static MiniMessage tags retain their normal meaning.

Use `registerNumericPlaceholder` when a custom resolver returns a `Number`. Lexel applies the [active number format](number-format.md) when it inserts the result.

Use `BuiltinPlaceholders.isReserved(name)` to check built-in identifiers case-insensitively before registration. Registration reports reserved identifiers and duplicate custom registrations separately.
