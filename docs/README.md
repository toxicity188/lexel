# Lexel API guide

Lexel compiles MiniMessage and bracket placeholders into a reusable Adventure `ComponentTemplate<P>`. The type parameter `P` is the caller's recipient type. Rendering takes a recipient and optional context, and returns a component for the caller to use.

| Task | Entry point | Guide |
| --- | --- | --- |
| Compile, combine and render | `Lexel.parse(...)`, `ComponentTemplate.map(...)`, `append(...)`, `build(...)` | [Component templates](component-template.md) |
| Pass render values | `Context.of(...)`, `Context.builder()`, `merge(...)` | [Context](context.md) |
| Register placeholders and queries | `LexelBuilder.registerPlaceholder(...)`, `registerAll(...)` | [Placeholders](placeholders.md) |
| Format numbers at render time | `LexelBuilder.numberFormat(...)`, `number-format` | [Number formatting](number-format.md) |
| Evaluate an expression | `[molang:...]`, `LexelBuilder.registerQuery(...)` | [MoLang](molang.md) |
| Reuse named messages | `LexelBuilder.dictionary(...)`, `[dict:key]` | [Dictionary](dictionary.md) |
| Choose translations | `LocaleProvider<P>`, `ComponentDefinition` | [Localization](localization.md) |
| Load configuration | `LexelGaml`, `LexelGson` | [YAML](gaml.md), [JSON](gson.md) |
| Configure a player builder | `BukkitLexel.register(...)`, `VelocityLexel.register(...)` | [Platforms](platforms.md) |
| Set up dependencies | Maven coordinates and Java requirements | [Packaging](packaging.md) |

## Lifecycle

1. Register callbacks and collect dictionary definitions on a builder. Decode dictionary configuration as data first.
2. Call `create()` to snapshot the configuration and compile dictionary definitions.
3. Call `parse(...)` once per source, or bind a config model with exact template types against the engine.
4. Call `build(player, context)` for each render. Send or store the returned component in your application.
5. On reload, build a new engine and recompile application templates before swapping them into use.

The [YAML guide](gaml.md) and [JSON guide](gson.md) use equivalent dictionary and message files and include Java callers with expected output.
