# gson

Register definitions before building the engine. A dictionary maps keys to strings or objects with required string `value` and optional `lang`. Locale objects contain only a string `value`. Unknown fields and non-string values fail. Tree adapters cannot recover duplicate input names already overwritten by a binder.

```java
var definitions = LexelGson.registerDefinitions(new GsonBuilder()).create();
var entries = definitions.fromJson(input, new TypeToken<Map<String, ComponentDefinition>>() {});
var engine = Lexel.<User>builder().dictionary(d -> d.putAll(entries)).create();
var binder = LexelGson.registerTemplates(new GsonBuilder(), engine,
    new TypeToken<ComponentTemplate<User>>() {}).create();
var messages = binder.fromJson(messageInput, new TypeToken<Messages<User>>() {});
```

Import `com.google.gson.reflect.TypeToken`. A model such as `record Messages<P>(Map<String,List<ComponentTemplate<P>>> groups) {}` uses the same registration for nested template fields. Deserialization of null follows binder rules. Executable templates have no serialization contract.

Example dictionary input:

```json
{
  "greeting": {"value": "Hello", "lang": {"ko_kr": {"value": "안녕하세요"}}},
  "welcome": "[dict:greeting] [context:name]"
}
```
