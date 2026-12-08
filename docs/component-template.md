# Component templates

`Lexel<P>.parse(String)` compiles a source. `parse(ComponentDefinition)` compiles the default source and every locale variant. Both return a `ComponentTemplate<P>`.

```java
import io.github.toxicity188.lexel.ComponentTemplate;
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.context.Context;
import net.kyori.adventure.text.Component;

public class TemplateExample {
    public static void main(String[] args) {
        Lexel<String> engine = Lexel.<String>builder()
            .registerPlaceholder("player", field -> {
                if (!field.equals("name")) {
                    throw new IllegalArgumentException("Unknown player field: " + field);
                }
                return (player, context) -> Component.text(player);
            })
            .create();

        ComponentTemplate<String> greeting = engine.parse(
            "<yellow>Hello, [player:name]!</yellow> Score: [context:score]");
        Context first = Context.builder().put("score", 7).build();
        Context second = first.toBuilder().put("score", 9).build();

        Component kai = greeting.build("Kai", first); // Hello, Kai! Score: 7
        Component ari = greeting.build("Ari", second); // Hello, Ari! Score: 9
        Component title = engine.parse("<bold>Lobby</bold>").build("Kai");
    }
}
```

`build(player)` supplies `Context.empty()`. Engine templates require non-null players and contexts. Callbacks must return a non-null component. Reuse compiled templates across threads when callbacks and platform access allow it.

Static templates reuse their deserialized component. Dynamic templates compile each placeholder occurrence once, then deserialize prepared MiniMessage markup with component insertion tags on each render. A string such as `<red>example` supplied through the context displays literally.

## Failure stages

| Stage | Examples |
| --- | --- |
| Register callbacks or entries | Duplicate registrations raise `IllegalArgumentException`. |
| Create an engine or parse a source | Unknown kinds, missing dictionary keys and malformed bracket placeholders raise `TemplateParseException`. Static MiniMessage errors can surface as Adventure's `ParsingException`. |
| Build a component | Missing context values, callback errors and failed MoLang evaluations can surface as `TemplateRenderException`. A dictionary cycle raises its subtype `DictionaryCycleException`. Dynamic MiniMessage parsing can also fail at build time. |

Inspect the cause for callback or parser errors. Placeholder diagnostics can include a source offset, locale and active dictionary path. Source length is limited to 65,536 Java string characters.
