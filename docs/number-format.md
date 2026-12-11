# Number formatting

Lexel formats Context numbers, MoLang results and custom numeric placeholders at insertion time. A new engine uses the Java `DecimalFormat` pattern `#,##0.##`, exposed as `Lexel.DEFAULT_NUMBER_FORMAT`. Read the engine snapshot through `Lexel.numberFormat()`. Calling `LexelBuilder.numberFormat(null)` disables the engine default. With no active pattern, Context and custom numbers use their string representation and MoLang uses its shortest plain decimal output.

```java
var engine = Lexel.<Locale>builder()
    .localeProvider(locale -> locale)
    .numberFormat("#,##0.00")
    .registerNumericPlaceholder("total", key -> (locale, context) -> context.get(key, BigDecimal.class))
    .create();
var template = engine.parse("Total: [total:amount]");
var context = Context.builder().put("amount", new BigDecimal("1234.5")).build();
var us = template.build(Locale.US, context); // Total: 1,234.50
var de = template.build(Locale.GERMANY, context); // Total: 1.234,50
```

In YAML, quote the pattern. JSON accepts the same string field name.

```yaml
value: 'Progress: [molang:q.progress]'
number-format: '0.0%'
lang:
  de:
    value: 'Fortschritt: [molang:q.progress]'
    number-format: '0.00%'
  en:
    value: 'Progress: [molang:q.progress]'
```

A definition can override the engine default with `new ComponentDefinition(value, lang, pattern)`. Its selected translation can override that pattern through `new LocalizedDefinition(value, pattern)`. Omitted and null definition patterns inherit. A source-backed dictionary entry starts with its caller's active pattern, then applies its own definition and translation overrides for that entry. Rendering a dictionary entry directly starts with the engine default.

A numeric placeholder's `|format="pattern"` suffix takes priority over the active pattern for that occurrence.

```
Total: [context:amount|format="#,##0.00"] | Share: [molang:q.share|format="0.0%"]
```

Use a double-quoted pattern at the end of the placeholder argument. Escape a literal double quote with `\"` and a backslash with `\\`. DecimalFormat uses single quotes for literal pattern text. An inline format on a Context placeholder requires a `Number` at render time. A typed custom placeholder registered with `registerNumericPlaceholder` can also use a suffix.

Write patterns with standard syntax, using `.` for the decimal separator and `,` for grouping. The resolved player locale supplies the display symbols, with `Locale.ROOT` used when the provider returns null. For example, `#,##0.00;(#,##0.00)` groups digits and puts negative values in parentheses, and `0.0%` displays a ratio as a percentage.

The Builder rejects blank or invalid patterns immediately. Lexel validates definition, translation, and inline patterns at template compilation. DecimalFormat uses half-even rounding by default. Pass `BigInteger` or `BigDecimal` for exact Context or custom values. MoLang formats the float's shortest decimal representation. NaN and either infinity fail during rendering even when the engine default is disabled. Each session owns its working formatters. Context and MoLang evaluation use the original values.
