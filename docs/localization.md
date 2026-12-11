# Localization

Provide a `LocaleProvider<P>` with `builder.localeProvider(...)`. The provider's `locale(player)` may return `null` to select default sources. Lexel resolves the locale once per top-level engine render. Each engine-owned dictionary descendant uses that locale to choose its own variant.

```java
import io.github.toxicity188.lexel.Lexel;
import io.github.toxicity188.lexel.config.ComponentDefinition;
import io.github.toxicity188.lexel.config.LocalizedDefinition;
import java.util.Locale;
import java.util.Map;

// Place these statements inside a method.
var engine = Lexel.<Locale>builder().localeProvider(locale -> locale).create();
var definition = new ComponentDefinition("Hello", Map.of(
    "ko_kr", new LocalizedDefinition("안녕하세요"),
    "ko", new LocalizedDefinition("안녕")
));
var template = engine.parse(definition);
var exact = template.build(Locale.KOREA);                 // 안녕하세요
var language = template.build(Locale.forLanguageTag("ko-KP")); // 안녕
var fallback = template.build(Locale.JAPAN);             // Hello
```

The order is exact language tag, language-only key, then `value`. A request for `ko-KP` can fall back to `ko`. It does not select a sibling regional variant such as `ko-KR`.

`ComponentDefinition(String value, Map<String, LocalizedDefinition> lang)` normalizes locale keys using Java's locale tags. For example, `ko_kr`, `ko-KR` and `KO_KR` become the same key. Invalid tags and duplicate normalized keys fail when constructing the definition. `new ComponentDefinition(value)` supplies an empty translation map. All variants compile up front, so invalid placeholders fail while loading even if the current player would use a different variant.

Lexel selects a source on the server. Adventure translatable components, such as those created by MiniMessage's `<lang:...>` tag, remain client-side translatable components. See the [YAML example](gaml.md) for regional and language-only fallbacks in the same render.

Translations may override `number-format`. A translation without one inherits the definition pattern. Formatting uses the resolved player locale even when text falls back to the default source. See [number formatting](number-format.md).
