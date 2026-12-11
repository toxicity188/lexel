# YAML binding with gaml

Add `io.github.toxicity188.lexel:lexel-gaml` using the [packaging guide](packaging.md). Use `LexelGaml.registerDefinitions(builder)` to load dictionary data, then `LexelGaml.registerTemplates(builder, engine, type)` to bind executable templates. To register adapters directly, use `definitionDeserializer()`, `definitionSerializer()` and `templateDeserializer(engine)`.

## dictionary.yml

The root maps dictionary keys to definitions. This example uses a string shorthand and an object with a language-only translation. `welcome` refers forward to `greeting`.

```yaml
welcome: '<yellow>[dict:greeting], [context:name]!</yellow>'
greeting:
  value: Hello
  lang:
    ko:
      value: 안녕하세요
```

## messages.yml

The root matches `Messages<P>` below. Each element under `lobby` becomes a compiled `ComponentTemplate<P>`.

```yaml
groups:
  lobby:
    - '[dict:welcome]'
    - value: 'Score: [molang:q.score]'
      lang:
        ko_kr:
          value: '점수: [molang:q.score]'
```

## Load and render

Save both files in your program's working directory. The expected visible text for `Locale.KOREA`, name `Kai` and score `7` is yellow `안녕하세요, Kai!` followed by `점수: 7` as a separate component.

```java
import io.github.toxicity188.gaml.GamlBuilder;
import io.github.toxicity188.gaml.reflect.TypeToken;
import io.github.toxicity188.lexel.gaml.LexelGaml;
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

public class GamlExample {
    public record User(Locale locale) {}
    public record Messages<P>(Map<String, List<ComponentTemplate<P>>> groups) {}

    public static void main(String[] args) throws Exception {
        var definitions = LexelGaml.registerDefinitions(new GamlBuilder()).create();
        var entries = definitions.fromYaml(Files.readString(Path.of("dictionary.yml")),
            new TypeToken<Map<String, ComponentDefinition>>() {});
        var engine = Lexel.<User>builder()
            .localeProvider(User::locale)
            .dictionary(dictionary -> dictionary.putAll(entries))
            .create();

        var templates = LexelGaml.registerTemplates(new GamlBuilder(), engine,
            new TypeToken<ComponentTemplate<User>>() {}).create();
        var messages = templates.fromYaml(Files.readString(Path.of("messages.yml")),
            new TypeToken<Messages<User>>() {});

        var user = new User(Locale.KOREA);
        var context = Context.builder().put("name", "Kai").put("score", 7).build();
        List<Component> lobby = messages.groups().get("lobby").stream()
            .map(template -> template.build(user, context))
            .toList();
    }
}
```

Register the exact `ComponentTemplate<User>` type. The same registration covers nested lists and maps of that type. Use the binder-specific `TypeToken` shown in the imports for both registration and decoding.

## Definition schema and validation

- Definitions and translations accept an optional string `number-format`. Omission and explicit null inherit the [active number format](number-format.md).

- A definition is a string shorthand or an object with required string `value` and optional `lang`.
- Omitted or explicit null `lang` means no translations. A non-null `lang` maps locale tags to objects containing a string `value`.
- Empty strings are valid. Numbers, booleans and null used as `value` are rejected. Quote scalar values that YAML would otherwise read as a different type.
- Unknown fields such as `langs` and duplicate normalized locale tags are rejected. A translation must be an object. Use `ko: { value: Hello }` inside `lang`.

gaml applies its nullability rules before invoking an adapter. A top-level YAML `null` can bind to a null template. A null nested field follows the field's gaml nullability contract. Mapping errors include the gaml path. Use the binder from `registerDefinitions` with `toYaml(definition)` to save source definitions, including translations. Executable templates can be loaded with `registerTemplates`.

See the [equivalent JSON example](gson.md) and [locale fallback rules](localization.md).
