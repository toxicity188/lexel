# dictionary

Register entries together with `builder.dictionary(d -> d.put("welcome", "[dict:greeting]!").put("greeting", "Hello"))`. Forward references work. Keys are case-sensitive, including dots. A render shares its context, locale and reference stack across engine-linked entries. Limits are 64 active references and 4096 expansions. Custom callbacks entering public build methods start a separate operation. To replace entries, remove them on `engine.newBuilder()` before registering replacements.
