# Number formatting

Set a Java `DecimalFormat` pattern to format Context numbers, MoLang results and custom numeric placeholders at insertion time.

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

The Builder provides the initial pattern. A definition can override it with `new ComponentDefinition(value, lang, pattern)`, and the selected translation can override that through `new LocalizedDefinition(value, pattern)`. Omitted and null patterns inherit. Source-backed dictionary entries inherit the referring template's active pattern and may override it within that entry. A dictionary entry rendered directly starts with the Builder default.

Write patterns with standard syntax, using `.` for the decimal separator and `,` for grouping. The resolved player locale supplies the display symbols, with `Locale.ROOT` used when the provider returns null. For example, `#,##0.00;(#,##0.00)` groups digits and puts negative values in parentheses, and `0.0%` displays a ratio as a percentage.

The Builder rejects blank or invalid patterns immediately. Lexel validates definition and translation patterns at template compilation, including translations the current player would skip. DecimalFormat handles rounding, with half-even as its default. Pass `BigInteger` or `BigDecimal` for exact Context or custom values. MoLang retains its float precision. Each render owns its formatters. Text and existing components are inserted as supplied, and formatting never changes Context or query values. With no active pattern, existing Context and MoLang output is preserved.
