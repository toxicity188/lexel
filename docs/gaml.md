# gaml

Register definitions before building the engine. A dictionary maps keys to strings or objects with required string `value` and optional `lang`. Locale objects contain only a string `value`. Unknown fields and non-string values fail. Tree adapters cannot recover duplicate input names already overwritten by a binder.

```java
var definitions = LexelGaml.registerDefinitions(new GamlBuilder()).create();
var entries = definitions.fromYaml(input, new TypeToken<Map<String, ComponentDefinition>>() {});
var engine = Lexel.<User>builder().dictionary(d -> d.putAll(entries)).create();
var binder = LexelGaml.registerTemplates(new GamlBuilder(), engine,
    new TypeToken<ComponentTemplate<User>>() {}).create();
var messages = binder.fromYaml(messageInput, new TypeToken<Messages<User>>() {});
```

Import `io.github.toxicity188.gaml.reflect.TypeToken`. A model such as `record Messages<P>(Map<String,List<ComponentTemplate<P>>> groups) {}` uses the same registration for nested template fields. Deserialization of null follows binder rules. Executable templates have no serialization contract.

Example dictionary input:

```yaml
greeting:
  value: Hello
  lang:
    ko_kr:
      value: 안녕하세요
welcome: '[dict:greeting] [context:name]'
```
