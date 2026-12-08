# placeholders

Use `[type:argument]` in visible MiniMessage text. The first colon separates the case-insensitive kind. `[Server]` is literal. Escape an opener with `\[`. Arguments allow nested brackets and quoted strings. Dynamic tag arguments, including hover text, are rejected. Untrusted callback output is inserted as a component. Register a resolver before creation, e.g. `builder.registerPlaceholder("user", arg -> (player, context) -> Component.text(player.name()))`. Duplicate kinds and unknown references fail at compilation or registration.
