# JSON binding with gson

Add `io.github.toxicity188.lexel:lexel-gson` using the [packaging guide](packaging.md). Use `LexelGson.registerDefinitions(builder)` to load dictionary data, then `LexelGson.registerTemplates(builder, engine, type)` to bind executable templates. To register adapters directly, use `definitionDeserializer()`, `definitionSerializer()` and `templateDeserializer(engine)`.

## dictionary.json

The root maps dictionary keys to definitions. This example uses a string shorthand and an object with a language-only translation. `welcome` refers forward to `greeting`.

```json
{
  "welcome": "<yellow>[dict:greeting], [context:name]!</yellow>",
  "greeting": {
    "value": "Hello",
    "lang": {
      "ko": {
        "value": "안녕하세요"
      }
    }
  }
}
```

## messages.json

The root matches `Messages<P>` below. Each element under `lobby` becomes a compiled `ComponentTemplate<P>`.

```json
{
  "groups": {
    "lobby": [
      "[dict:welcome]",
      {
        "value": "Score: [molang:q.score]",
        "lang": {
          "ko_kr": {
            "value": "점수: [molang:q.score]"
          }
        }
      }
    ]
  }
}
```

## Load and render

Save both files in your program's working directory. The expected visible text for `Locale.KOREA`, name `Kai` and score `7` is yellow `안녕하세요, Kai!` followed by `점수: 7` as a separate component.

```java
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import io.github.toxicity188.lexel.gson.LexelGson;
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.context.Context;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;

public class GsonExample {
    public record User(Locale locale) {}
    public record Messages<P>(Map<String, List<ComponentTemplate<P>>> groups) {}

    public static void main(String[] args) throws Exception {
        var definitions = LexelGson.registerDefinitions(new GsonBuilder()).create();
        var entries = definitions.fromJson(Files.readString(Path.of("dictionary.json")),
            new TypeToken<Map<String, ComponentDefinition>>() {});
        var engine = Lexel.<User>builder()
            .localeProvider(User::locale)
            .dictionary(entries)
            .create();

        var templates = LexelGson.registerTemplates(
            definitions.newBuilder(),
            engine,
            new TypeToken<ComponentTemplate<User>>() {}
        ).create();
        var messages = templates.fromJson(Files.readString(Path.of("messages.json")),
            new TypeToken<Messages<User>>() {});

        var user = new User(Locale.KOREA);
        var context = Context.of(Map.of("name", "Kai", "score", 7));
        List<Component> lobby = messages.groups().get("lobby").stream()
            .map(template -> template.build(user, context))
            .toList();
    }
}
```

Register the exact `ComponentTemplate<User>` type. The same registration covers nested lists and maps of that type. Use the binder-specific `TypeToken` shown in the imports for both registration and decoding.

## Host adapters

`registerTemplates` works on a fresh builder. It installs a fallback reader for the final `ComponentDefinition` record at hierarchy priority. An exact definition adapter registered before or after this call wins. The template adapter asks the current Gson context to read each definition, then calls `engine.parse`. Host errors propagate without retrying the default reader.

The example uses `definitions.newBuilder()` to retain the original binder settings. If you supply your own exact definition adapter alongside `registerDefinitions`, register your adapter last among exact adapters. Use `registerDefinitions` for canonical source serialization.

For a host that already supplies definition decoding through a hierarchy adapter, register only the template reader. This leaves all existing priorities intact and requires a definition reader on the host.

```java
var type = new TypeToken<ComponentTemplate<User>>() {};
var builder = definitions.newBuilder();
builder.registerTypeAdapter(type.getType(), LexelGson.templateDeserializer(engine));
```

## Definition schema and validation

- Definitions and translations accept an optional string `number-format`. Omission and explicit null inherit the [active number format](number-format.md).

- A definition is a string shorthand or an object with required string `value` and optional `lang`.
- Omitted or explicit null `lang` means no translations. A non-null `lang` maps locale tags to objects containing a string `value`.
- Empty strings are valid. Numbers, booleans and null used as `value` are rejected. Quote scalar values that JSON would otherwise read as a different type.
- Unknown fields such as `langs` and duplicate normalized locale tags are rejected. A translation must be an object. Use `"ko": {"value": "Hello"}` inside `lang`.

Gson can return Java `null` for a JSON `null` definition or template before invoking an adapter. Validate required fields in your config model. The adapter reads a JSON tree, so its errors may lack the full input path. Duplicate names already collapsed into a `JsonObject` cannot be recovered. Use the binder from `registerDefinitions` with `toJson(definition)` to save source definitions, including translations. Executable templates can be loaded with `registerTemplates`.

See the [equivalent YAML example](gaml.md) and [locale fallback rules](localization.md).
