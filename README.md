# Lexel

Lexel builds Adventure components from MiniMessage, context placeholders, dictionaries and MoLang expressions. Compile reusable templates before rendering for a player.

```java
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.context.Context;

class Example {
    public static void main(String[] args) {
        var engine = Lexel.<String>builder()
            .dictionary(d -> d.put("welcome", "<green>Hello"))
            .create();
        var template = engine.parse("[dict:welcome] [context:name]! Score: [molang:q.score]");
        var context = Context.builder().put("name", "Kai").put("score", 7).build();
        System.out.println(template.build("player", context));
    }
}
```

Use `implementation("io.github.toxicity188.lexel:lexel-core:1.0.0")`. Add `lexel-bukkit`, `lexel-velocity`, `lexel-gaml` or `lexel-gson` under the same group and version as needed. Build with `./gradlew clean test check build javadoc`. See the [guide](docs/README.md) for runtime dependencies, platform constraints and binding examples.
