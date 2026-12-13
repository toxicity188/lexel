# Lexel

Lexel is a Java library for building [Adventure](https://github.com/PaperMC/adventure) components from MiniMessage templates. Compile a message once, then render it for each recipient with that recipient's context and locale. Bracket placeholders can read context values, include dictionary entries, evaluate MoLang expressions, or call application code. Your application decides where to send the resulting component.

## Java version

Core, Velocity and the configuration binders require Java 21 or newer. The Paper adapter targets Paper 26.3 and requires Java 25. Use JDK 25 to build Lexel from source.

## Dependencies

Use the following Gradle Kotlin DSL setup when the Lexel version you need is available on Maven Central. The RedLance repository supplies the MochaFloats runtime.

```kotlin
repositories {
    mavenCentral()
    maven("https://repo.redlance.org/public")
}

dependencies {
    implementation("io.github.toxicity188.lexel:lexel-core:1.1.0")
}
```

Use the same version for all Lexel modules. The Paper and Velocity adapters expect the host to supply its platform API. See [packaging](docs/packaging.md) for dependency and artifact details.

## Modules

All artifacts use the Maven group `io.github.toxicity188.lexel`. Each adapter exposes core transitively.

| Artifact | Use it for |
| --- | --- |
| `lexel-core` | Templates, context, placeholders, dictionaries, localization and MoLang |
| `lexel-bukkit` | Paper player templates, player queries and optional PlaceholderAPI support |
| `lexel-velocity` | Velocity player templates, effective locale and current server |
| `lexel-gaml` | YAML definitions and typed template deserialization through gaml |
| `lexel-gson` | JSON definitions and typed template deserialization through Gson |

## Features

- **Reusable templates.** Compile with `Lexel.parse(...)` and render with `ComponentTemplate.build(player, context)`. Use standard MiniMessage styling around bracket placeholders in visible text. Context strings are inserted as literal component text. See [templates](docs/component-template.md), [context](docs/context.md) and [placeholders](docs/placeholders.md).
- **Shared messages and translations.** Reference dictionary entries by key. Each entry tries the recipient's exact locale, then its language, then the default source. See [dictionaries](docs/dictionary.md) and [localization](docs/localization.md).
- **Number formatting.** Numbers default to `#,##0.##`. Change the pattern in Java, with `number-format` in YAML or JSON, or on an individual placeholder. See [number formatting](docs/number-format.md).
- **Numeric expressions.** Use MoLang with numeric or boolean context values and application-supplied query providers. See [MoLang](docs/molang.md) for supported expressions and limits.
- **Typed configuration.** Load dictionary definitions before creating the engine. Then deserialize template fields, including templates inside nested maps and lists, through [gaml](docs/gaml.md) or [Gson](docs/gson.md).
- **Platform adapters.** Start with a typed builder or apply `BukkitLexel.register(builder)` or `VelocityLexel.register(builder)` to your existing player builder. See [platforms](docs/platforms.md) for optional PlaceholderAPI registration and supported versions.

## Example

This example compiles a localized greeting and renders it twice with different values. The first render selects a Korean dictionary translation. The second uses its default value.

```java
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.config.LocalizedDefinition;
import io.github.toxicity188.lexel.context.Context;
import java.util.Locale;
import java.util.Map;
import net.kyori.adventure.text.Component;

public class Example {
    record User(String name, Locale locale) {}

    public static void main(String[] args) {
        var engine = Lexel.<User>builder()
            .localeProvider(User::locale)
            .dictionary(dictionary -> dictionary.put("greeting", new ComponentDefinition(
                "Hello", Map.of("ko", new LocalizedDefinition("안녕하세요")))))
            .create();

        ComponentTemplate<User> welcome = engine.parse(
            "<green>[dict:greeting], [context:name]!</green> Score: [molang:q.score]");

        Component korean = render(welcome, new User("Kai", Locale.KOREA), 7);
        Component english = render(welcome, new User("Ari", Locale.US), 9);
        // Visible text: 안녕하세요, Kai! Score: 7
        // Visible text: Hello, Ari! Score: 9
    }

    private static Component render(ComponentTemplate<User> template, User user, int score) {
        var context = Context.of(Map.of("name", user.name(), "score", score));
        return template.build(user, context);
    }
}
```

To store the same dictionary in YAML, use the following definition with `LexelGaml.registerDefinitions(...)`. The [YAML guide](docs/gaml.md) shows how to load the file and bind templates against the resulting engine. The [JSON guide](docs/gson.md) shows the equivalent workflow with Gson.

```yaml
greeting:
  value: Hello
  lang:
    ko:
      value: 안녕하세요
```

## Build from source

Run the wrapper with JDK 25.

```sh
./gradlew clean test check build javadoc
```

Use `gradlew.bat clean test check build javadoc` on Windows. See [packaging](docs/packaging.md) for local consumer checks and release configuration.

## Documentation

The [API guide](docs/README.md) indexes examples by task and shows where to register, compile and render templates.

## License

Lexel is licensed under the [MIT License](LICENSE.md).
