# Dictionary

A dictionary gives reusable templates case-sensitive keys. Dots are part of a key. Use `[dict:key]` in visible text or look up a template through `engine.dictionary().get(key)`.

```java
var engine = Lexel.<String>builder()
    .dictionary(d -> d.put("welcome", "[dict:chat.prefix] [context:name]"))
    .dictionary(d -> d.put("chat.prefix", "<gold>Welcome,</gold>"))
    .create();

var template = engine.parse("[dict:welcome]");
var context = Context.of("name", "Kai");
var original = template.build("Kai", context); // Welcome, Kai

var updated = engine.newBuilder()
    .dictionary(d -> d.remove("chat.prefix").put("chat.prefix", "Hello,"))
    .create();
var result = updated.parse("[dict:welcome]").build("Kai", context); // Hello, Kai
```

Entries can be source strings, `ComponentDefinition` values or caller-supplied `ComponentTemplate<P>` callbacks. Use `putAll(Map<String, ComponentDefinition>)` for definitions decoded from [YAML](gaml.md) or [JSON](gson.md). Forward references work across contributions because the builder collects keys before compiling definitions. Use `remove(key)` before replacing an entry. Duplicate keys fail at registration.

`dictionary().get(key)` returns `null` for a missing key. `contains(key)`, `keys()` and `entries()` inspect the dictionary. The exposed collections are unmodifiable. An unknown `[dict:key]` in a source fails at compilation, including during engine creation for dictionary entries. Existing templates stay linked to their original engine. Source-based entries copied by `newBuilder()` compile against the new engine.

Use `builder.dictionary(definitions)` to add a decoded map directly. Like `DictionaryBuilder.putAll`, it registers keys in iteration order and keeps earlier entries if a later entry fails. Use the callback form when removing or replacing keys.

## Nested rendering

Engine-owned dictionary descendants use the same player, context, locale and reference path. Active paths such as `a -> b -> a` fail with `DictionaryCycleException`. Sibling references such as `[dict:chat.prefix] [dict:chat.prefix]` are valid. Each render allows 64 active dictionary references and 4,096 total expansions.

Caller-supplied templates receive the same player and context. Any public `build(...)` call they make starts a separate render with its own limits and cycle tracking.
