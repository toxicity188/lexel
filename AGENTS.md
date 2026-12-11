# Lexel — implementation specification

## 1. Purpose and working rules

Lexel is a contextual Adventure text engine, not a plugin, a replacement for MiniMessage, or a string interpolation utility. Compile a source definition into a reusable `(P, Context) -> Component` function, then render with a particular player and context. Provide bracket placeholders, MoLang, shared dictionaries and locale-specific definitions. Integrate YAML through gaml and JSON through Gson as optional modules.

Read existing repository instructions, build configuration, sources and tests before changes. Preserve existing user edits and conventions. Implement the smallest cohesive solution; reuse existing APIs rather than cloning their implementation. User-facing communication and implementation reports are Korean; source identifiers, Javadoc, README and docs are English unless repository rules say otherwise. Do not commit, push, release or publish without explicit permission.

## 2. Build and module boundaries

Use Gradle Kotlin DSL, Java-first API, Java 17 bytecode where dependency and platform compatibility permit, JetBrains nullability annotations and JUnit Jupiter. Verify the actual stable dependency versions, repositories, Java requirements, platform support and Gradle compatibility before selecting and pinning them. Do not assume development-branch APIs exist in a released artifact. If Java 17 cannot support a selected dependency, prefer a compatible release or isolate platform requirements; document any unavoidable baseline change. Use group `io.github.toxicity188.lexel` unless the repository already specifies another group.

```
lexel/
  core/       -> lexel-core
  bukkit/     -> lexel-bukkit
  velocity/   -> lexel-velocity
  gaml/       -> lexel-gaml
  gson/       -> lexel-gson
  docs/
```

- `core`: Adventure API, MiniMessage, MochaFloats parser/runtime; no Bukkit, Velocity, gaml, Gson or direct YAML/JSON dependencies.
- `bukkit`, `velocity`: depend on core; platform APIs are compile-only and must not be embedded. Bukkit PlaceholderAPI is optional and compile-only. Prefer Paper-compatible Bukkit APIs with the supported minimum explicitly documented; do not claim plain Spigot support without testing or a suitable Adventure bridge.
- `gaml`, `gson`: depend on core and their respective binder; neither depends on the other nor on platform APIs. Expose binder dependencies as API when public signatures use their types. Do not shade or relocate shared API types (Adventure, gaml, Gson, platform APIs). MochaFloats is private; if embedded, relocate it under `io.github.toxicity188.lexel.internal.molang.libs` and preserve notices. Verify published POM/module metadata and runtime isolation; do not use minimize on reflection-heavy code. No duplicate core copies in platform artifacts.
- Configure Java sources/Javadoc JARs and consistent Maven publications using existing repository conventions; if creating a new project, Vanniktech Maven Publish is a reasonable default. Do not introduce credentials or perform actual remote publication. Test artifacts using a local consumer. Keep dependency versions centralized where useful, not at the expense of simple builds.

Suggested package layout:

```
io.github.toxicity188.lexel
  Lexel, LexelBuilder, ComponentTemplate
  context/Context, ContextBuilder
  placeholder/PlaceholderResolver
  dictionary/Dictionary, DictionaryBuilder
  localization/LocaleProvider
  molang/QueryProvider
  config/ComponentDefinition, LocalizedDefinition
  exception/...
  internal/parser, internal/render, internal/molang, internal/dictionary
io.github.toxicity188.lexel.bukkit/BukkitLexel, BukkitLexelBuilder
io.github.toxicity188.lexel.velocity/VelocityLexel, VelocityLexelBuilder
io.github.toxicity188.lexel.gaml/LexelGaml
io.github.toxicity188.lexel.gson/LexelGson
```

Public contracts below are the target, not an excuse to introduce unnecessary abstractions. Method spelling may be adjusted for Java type safety or actual dependency signatures; report deviations. Use records for value data, not for arbitrary executable templates. Keep implementation details internal and exclude them from public API docs.

## 3. Core public API

```java
@FunctionalInterface
public interface ComponentTemplate<P> {
    Component build(P player, Context context);
    default Component build(P player) {
        return build(player, Context.empty());
    }
}

public interface Lexel<P> {
    static <P> LexelBuilder<P> builder(); // conceptual signature; implement body
    ComponentTemplate<P> parse(String source);
    ComponentTemplate<P> parse(ComponentDefinition definition);
    Dictionary<P> dictionary();
    LexelBuilder<P> newBuilder();
}
```

`LexelBuilder<P>` supports `miniMessage(MiniMessage)`, `localeProvider(LocaleProvider<P>)`, `registerPlaceholder(String, PlaceholderResolver<P>)`, `registerQuery(String, QueryProvider<P>)`, `dictionary(Consumer<DictionaryBuilder<P>>)`, `create()` and documented error/limit options as needed. Use a generic shared builder with a self type or a small composition wrapper if needed to retain platform-specific fluent methods. Do not duplicate engine logic in platform builders. `BukkitLexel.builder()` and `VelocityLexel.builder()` are typed entry points returning builders for their respective Player classes; they need not be separate runtime implementations if delegation suffices.

The engine snapshots registrations and dictionary definitions at creation. `newBuilder()` copies original definitions and options; compiled dictionary references must resolve against the new engine, not accidentally retain the old engine. Explicit caller-provided functions may retain caller-owned state. Registry changes require creating a new engine. No global singleton registry. All inputs except explicitly nullable lookups/providers are non-null; outputs of successful rendering are non-null. No player is retained in a compiled template or global cache. Document thread-safety: engine and built-in templates are reusable concurrently, subject to thread safety of custom callbacks and platform restrictions. No scheduler or implicit sending of messages.

## 4. Context and render session

```java
public interface Context {
    static Context empty(); // implement body
    static ContextBuilder builder(); // implement body
    @Nullable Object get(String key);
    <T> @Nullable T get(String key, Class<T> type);
    boolean contains(String key);
    Map<String, Object> values();
    ContextBuilder toBuilder();
}
@FunctionalInterface
public interface LocaleProvider<P> {
    @Nullable Locale locale(P player);
}
@FunctionalInterface
public interface QueryProvider<P> {
    double evaluate(P player, Context context);
}
```

ContextBuilder `put(String,Object)`, `remove(String)` and `build()` are mutable; built Context uses an immutable defensive map copy, not deep immutability of arbitrary values. Reject null keys/values; use absence for missing values. Typed get returns null only for absence; incompatible types fail with key and expected type. Context is not a render-state container. Values can be numbers, booleans, strings, Adventure ComponentLike or arbitrary caller objects for custom resolvers; built-in context text rendering supports safe scalar/ComponentLike types and rejects unsupported types instead of blindly parsing `toString()` as MiniMessage.

Internal render session contains the player, original Context, resolved locale, dictionary reference stack and operation limits. Resolve locale once per top-level invocation. Every engine-owned nested dictionary render uses that same session. Do not call the public build entry point recursively for internal dictionary references because it would reset cycle tracking. Avoid ThreadLocal where explicit session passing works. Arbitrary custom functions that re-enter the engine via public API start a new operation; document this boundary and do not claim to detect arbitrary recursion in user code.

## 5. Placeholder grammar and rendering

Support standard MiniMessage tags unchanged and bracket placeholders of form `[type:argument]` (first colon separates kind; rest is argument). Kind is a case-normalized ASCII identifier, for example `[player:name]`, `[context:damage]`, `[dict:prefix]`, `[molang:math.abs(q.player_health)]`. Dictionary keys are case-sensitive; do not split dictionary keys on dots. Literal square brackets such as `[Server]` are not placeholders. `\[` escapes a placeholder opener, `\]` escapes a closing bracket where relevant, and escaped backslashes must round-trip without consuming MiniMessage's own escapes. Define and test malformed known placeholder handling, nested brackets in expressions, quoted strings, escaped quotes, ternary `?:`, colons in custom arguments, and literal brackets. Do not use a single flat regex to parse MoLang array access. Keep a small linear scanner, preserving source offsets for diagnostics. Nested brackets inside arguments are argument syntax, not recursively evaluated placeholders unless a resolver explicitly opts in.

```java
@FunctionalInterface
public interface PlaceholderResolver<P> {
    ComponentTemplate<P> compile(String argument);
}
```

Compile each occurrence once; callbacks run with current player/context on each render. Reject unknown kinds and duplicate normalized registrations by default. Use `BuiltinPlaceholders` for reserved identifiers and report reserved and duplicate registrations separately. Reject malformed recognized placeholders with offset and source information. Built-in kinds: `context`, `dict`, `molang`; platform kinds: `player`, optionally `papi`. Missing context values and dictionary keys fail with descriptive exceptions by default; an explicit lenient policy may preserve the original placeholder if needed, but never silently substitute arbitrary zero/empty values. Do not swallow callback exceptions. Results are Adventure Components, not trusted markup strings. Do not recursively scan or parse placeholder output; only explicit dictionary rendering or custom engine calls may interpret additional templates.

### Correctness-first MiniMessage integration

- At compile time scan supported bracket placeholders, resolve their factories and prepare an immutable render plan. Static templates may be deserialized once and cached as Components.
- For dynamic templates, prefer replacing bracket syntax with collision-free generated MiniMessage insertion tags and supplying an invocation-local TagResolver, using the actual released Adventure API (e.g. insertion/Placeholder.component). Ensure original source cannot spoof generated tag names; do not consume arbitrary MiniMessage escapes. Dynamic text is inserted as `Component.text(...)`, never concatenated into MiniMessage source for parsing. Explicit Component styles win over inherited defaults; verify this with tests.
- This approach may deserialize rewritten MiniMessage per render; do not falsely describe it as a fully compiled MiniMessage AST. Do not depend on internal Adventure parser APIs. Optimize static paths first. An optional `TextReplacementConfig` fast path is allowed only when equivalent to insertion semantics, with tests. A plain token in a pre-parsed Component can be split by gradient/rainbow, and may not preserve hover/translation semantics. Do not implement an incorrect universal replaceText fast path or repeatedly traverse per placeholder.
- Initial supported bracket positions are visible text, including nested styles and supported hover show_text content. Do not treat bracket tokens as dynamic raw click commands, URL values, font keys or other MiniMessage tag arguments. Either support hover text using MiniMessage-aware parsing with tests, or reject such positions explicitly and document the limitation; do not silently corrupt them. Ordinary MiniMessage hover/click/lang tags without bracket placeholders retain normal behavior. Test gradient/rainbow using actual dynamic text length, nested styles, inherited style, escaped literal tokens and untrusted inputs such as `<click:...>` returned by a placeholder. Preserve Adventure translatable components and normal `<lang:...>` behavior.

## 6. MoLang

Use PlayerAnimationLibrary/mochafloats, not a homemade expression parser. Inspect actual released parser/runtime signatures. Development branch exposes `MolangParser.parser(String)`, `parseAll()`, `MolangInterpreter.standard(...)`, `eval(List<Expression>, Consumer<Scope>)`, `Scope` and `MutableObjectBinding`; treat these as reference points, not pinned release promises. Prefer parser and interpreter modules without runtime JVM compiler unless needed. Parse at template compile time, close parser via try-with-resources, retain immutable parsed expression lists; evaluate against invocation-local bindings. If AST or interpreter mutability differs in selected release, verify safe reuse or isolate it.

`[molang:math.abs(q.player_health)]`, `[molang:q.hello_count]`, `[molang:q.values[0]]` are valid grammar examples; array query values are optional beyond the initial numeric/boolean Context contract and must either be implemented and tested or explicitly rejected with documentation. `q` and `query` alias the same query binding. Context numeric/boolean values take precedence over registered QueryProvider for matching normalized names; booleans convert to 0/1. Do not permit nonnumeric values to silently mask numeric queries. Use a lazy lookup or evaluate only referenced queries; avoid eager computation of unrelated providers. If needed, inspect actual ObjectValue/Function contracts before implementing lazy bindings. Unknown query behavior must be defined and tested against the chosen runtime (prefer explicit failure; if MoLang deliberately returns zero, document and provide strict handling where possible). No unrestricted reflective access to players or arbitrary Java objects via script bindings. Scope.copy is shallow: fresh mutable q/query, v/variable and t/temp for each evaluation; verify no cross-player, nested or concurrent leakage. Do not store player-specific interpreter state globally.

Reject unsupported or non-finite results. With formatting disabled and no override, use locale-independent MoLang output: integral float `10.0` -> `10`, `-0.0` -> `0`, fractional float -> shortest sensible decimal (no double-conversion artifacts); allow a configurable formatter if needed. Preserve float precision limits. Set bounded expression/source lengths, nesting, evaluation steps where supported. If selected release lacks a reliable evaluation budget, restrict initial MoLang grammar to bounded expressions and reject loops/unbounded constructs rather than running unrestricted scripts. Surface parse and evaluation failures with expression and template location; never silently return zero due to an error handler. Do not perform speculative bytecode optimization.

## 7. Dictionary and localization

```java
public record LocalizedDefinition(String value) { }
public record ComponentDefinition(String value, Map<String, LocalizedDefinition> lang) { }
public interface Dictionary<P> {
    @Nullable ComponentTemplate<P> get(String key);
    boolean contains(String key);
    Set<String> keys();
    Map<String, ComponentTemplate<P>> entries();
}
```

Records are format-independent and validate non-null value (empty string allowed), non-null translation entries and normalized locale collisions. Omitted lang becomes an immutable empty map, explicit null lang may also mean empty; reject explicit null value. Defensively copy maps preserving insertion order when exposed. No gaml/Gson annotations in core. `DictionaryBuilder<P>` supports put(key,String), put(key,ComponentDefinition), put(key,ComponentTemplate<P>), putAll(Map<String,ComponentDefinition>) and clear/remove if needed for newBuilder; reject duplicate keys unless explicit replacement API is used. Dictionary maps/keys exposed as immutable snapshots (callbacks themselves not deeply immutable). Accept multiple dictionary contributions on one engine; no silent collisions. Collect definitions before linking/compiling all dictionary entries, supporting forward references and nested entries. Missing dictionary references in static source should fail at creation/parse where possible. User-supplied templates have the same player and Context inputs but are opaque and cannot be statically inspected.

At render, resolve `[dict:key]` through current engine dictionary and render using the same session and locale. Detect active reference cycles, including self-reference and locale-dependent cycles, with a path such as `a -> b -> a`; do not catch StackOverflowError as the normal cycle mechanism. Repeated sibling references are valid. Always unwind stack in finally. Bound dictionary depth (default 64) and total expansions per render (e.g. 4096), including broad acyclic fan-out. Reject invalid definitions rather than guessing values. Reload by creating a new engine and atomically replacing the caller-held reference; no mutable global reload mechanism required.

LocaleProvider selects a player's locale, or null if unknown. Normalize tags using Locale and Locale.ROOT, allow `ko_kr`, `ko-KR`, `KO_KR`; validate invalid tags and reject duplicate normalized keys. Prefer exact normalized locale, then language-only, then definition.value. Keep the selected locale for all dictionary descendants; each child independently applies fallback. Do not recursively apply a `lang` inside a LocalizedDefinition (v1 only value). Locale resolution is server-side and does not replace Adventure client-side translatable components. Optionally support explicit per-render locale override only if justified; do not overload Context magic keys without documentation.

## 8. YAML and JSON formats and integrations

Canonical input schema shared by both modules:

```yaml
korea:
  value: Korea
  lang:
    ko_kr:
      value: 한국
word:
  value: '<yellow>Hello world!'
  lang:
    ko_kr:
      value: '<yellow>안녕하세요, [dict:korea]!'
hello_message:
  value: '[dict:word] Count: [molang:q.hello_count]'
```

```json
{
  "korea": {"value": "Korea", "lang": {"ko_kr": {"value": "한국"}}},
  "word": {"value": "<yellow>Hello world!", "lang": {"ko_kr": {"value": "<yellow>안녕하세요, [dict:korea]!"}}},
  "hello_message": {"value": "[dict:word] Count: [molang:q.hello_count]"}
}
```

A single template definition accepts the object form above or shorthand string (equivalent to `value` with no translations). Root dictionary is a mapping from key to definition. `value` must be a string; do not coerce numbers or booleans. `lang` is optional; locale entries are objects with required string value. Reject unknown definition/translation fields consistently in both formats so typos are visible. Validate duplicate keys where the binder makes detection possible; Gson JsonObject tree may already have discarded duplicate input names, so document limits or use streaming validation rather than claim impossible detection. YAML syntax, comments, file updates and persistence remain gaml's responsibility. JSON parsing remains Gson's responsibility. No custom YAML/JSON parser. Both integrations must produce equivalent immutable core definitions and compile using the same engine API. Keep format decoding thin and share validation in core where appropriate. Do not assume core record constructors can enforce Gson invariants without checking actual behavior; explicitly validate at decode boundary. For gaml, missing lang requires explicit handling; core must not add @YamlNullable solely for this purpose.

### gaml integration

Inspect https://github.com/toxicity188/gaml actual release (or existing project dependency) and its `YamlDeserializer<T>`, `GamlBuilder.registerDeserializer`, `TypeToken`, `YamlElement`, `DeserializationContext` APIs. Provide `LexelGaml` static helpers:

```java
// Target signatures; use actual gaml types and null contracts.
static YamlDeserializer<ComponentDefinition> definitionDeserializer();
static <P> YamlDeserializer<ComponentTemplate<P>> templateDeserializer(Lexel<P> lexel);
static GamlBuilder registerDefinitions(GamlBuilder builder);
static <P> GamlBuilder registerTemplates(GamlBuilder builder, Lexel<P> lexel,
    io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<P>> type);
```

`definitionDeserializer` converts a YAML scalar string or mapping to validated definition including missing lang handling, using gaml tree/context facilities. `templateDeserializer` delegates decoding then `lexel.parse(definition)`; no ad hoc parsing or player rendering at load time. Register exact parameterized tokens, not only the raw ComponentTemplate class. A dictionary can be read as `Map<String,ComponentDefinition>` with a registered definition adapter, then passed to Lexel builder. Support directly binding nested records with template fields, including `Map<String,List<ComponentTemplate<P>>>`. Handle explicit null templates according to gaml's documented null contract (nullable reference may yield null; do not pretend the deserializer receives null if binder bypasses it). Include path/cause in errors.

### Gson integration

Inspect https://github.com/google/gson selected stable version. Provide equivalent `LexelGson` static helpers using `JsonDeserializer<ComponentDefinition>`, `JsonDeserializer<ComponentTemplate<P>>`, `GsonBuilder` and Gson's `TypeToken<ComponentTemplate<P>>`. Use exact type registration, not type hierarchy interception for unrelated player types. Match the gaml schema and validation rules; propagate JSON path/context when available (tree deserializer may not know full path). Respect Gson null handling. Register definitions and templates without modifying an existing built Gson instance. Demonstrate loading nested records and generic maps/lists.

```java
record Messages<P>(ComponentTemplate<P> welcome) {}
// After loading definitions and creating the engine:
var yamlType = new io.github.toxicity188.gaml.reflect.TypeToken<ComponentTemplate<User>>() {};
var jsonType = new com.google.gson.reflect.TypeToken<ComponentTemplate<User>>() {};
var yamlBinder = LexelGaml.registerTemplates(new GamlBuilder(), lexel, yamlType).create();
var jsonBinder = LexelGson.registerTemplates(new GsonBuilder(), lexel, jsonType).create();
// Read Messages<User> using each binder's own TypeToken.
```

Do not promise serialization of executable templates: arbitrary lambdas have no reversible source representation. Core definitions remain binder-independent records. Use binder-specific raw records to read and write source definitions, with adapters handling shorthand and strict validation. Keep loading dictionary definitions (before engine creation) separate from binding compiled templates (after engine creation) to avoid initialization cycles. Tests must cover malformed fields, missing lang, explicit null behavior, string shorthand, identical YAML/JSON render output, exact player-type registration and nested generic models.

## 9. Platform features

`BukkitLexel.builder()` supplies Bukkit/Paper Player locale and `[player:name]`, `[player:display_name]`, `[player:uuid]`, `[player:world]`; use Adventure display name where actual supported platform API exposes it, otherwise document explicit legacy bridge. Register numeric query providers `player_health`, `player_level` where available. Optional `.placeholderAPI()` enables `[papi:player_name]` through `PAPIComponents.setPlaceholders(player, Component.text("%" + argument + "%"))`. Verify installed/enabled plugin availability via platform API before linking; isolate references to optional dependency in a separate hook class loaded only if available. Explicit enablement failure reports hook name and cause through a documented warning/diagnostic mechanism; other features continue to work, and unavailable papi references have an explicit error/preserve policy. No PAPI classes in core or required runtime dependency. Insert the returned Adventure component directly. String expansions are inserted literally.

`VelocityLexel.builder()` supplies Player locale using actual Velocity API, including absent settings fallback; `[player:name]`, `[player:uuid]`, `[player:server]`, `[player:locale]`. Define disconnected server behavior (e.g. empty plain text or documented error). No server-side health query unless supplied by caller. Both platform builders retain custom registry/query/dictionary options. Do not retain players or schedule work; caller is responsible for Bukkit/Paper/Folia/Velocity thread restrictions. No plugin entry points or plugin descriptors unless specifically required to test a supported platform integration.

## 10. Errors, performance and API contracts

Use a small exception hierarchy: LexelException, TemplateParseException, TemplateRenderException, DictionaryCycleException (render subtype or documented equivalent). Report placeholder kind, argument, source position, dictionary key/reference chain, locale and underlying cause where available; avoid sensitive player data in logs. Do not catch Error broadly. Resolve known errors at compile/creation time, runtime-dependent errors at render. Never return a misleading successful empty Component for a failure. Bound input length, scanner depth, dictionary expansion and MoLang evaluation. Use per-render state, immutable compiled plans, static Component cache, prepared expressions, immutable map lookups. No global cache of rendered player components, no unbounded cache by input string, no speculative parallelism or JIT compilation. Avoid work on unused query providers. No blanket promises of zero allocations or thread safety for custom callbacks. Document all nullability, mutability, snapshot vs view, stream ownership and exceptions. Public methods should not expose MochaFloats types unless explicitly requested. Prefer actual existing APIs over duplicate wrappers.

## 11. Verification and docs

Use JUnit Jupiter and test the actual public call paths, not only helpers. Add regression tests for bugs before fixing them. Required core cases:

- static and dynamic rendering, standard MiniMessage color/bold/gradient/rainbow/hover/translation behavior, literal bracket text and escapes, multiple placeholders, malformed input, nested brackets and quoted MoLang arguments, safe insertion of untrusted markup;
- registry custom resolver compiled once and evaluated per call, duplicate/unknown kinds, Context missing/type mismatch, two players/contexts with no state leakage, concurrent renders, static Component reuse;
- MoLang numeric math, q/query aliases, context override, lazy queries, float formatting, invalid expression, non-finite output, bounded evaluation and variable isolation;
- dictionary forward reference, nested and repeated references, missing reference, self and mutual cycles, locale-dependent cycles, depth/expansion limit, newBuilder references not pointing to old dictionary;
- Locale exact/language/default fallback, case and separator normalization, missing locale, duplicate locale key rejection, nested dictionaries resolving independently;
- gaml and Gson integration: shared YAML/JSON fixture equivalence, string/object definitions, missing and invalid fields, nested records and generic maps/lists of templates, caller-selected exact token, null contract, diagnostics; no platform dependencies in these modules;
- Bukkit/Velocity typed builder API, locale, player names, missing optional plugin, successful PAPI integration path and absent server settings; use stubs or suitable test fixtures and clearly distinguish mocks from real-server tests. Verify class loading without PAPI installed;
- published JARs, module metadata, POM dependencies and notices, local consumer smoke test (including different original MochaFloats version if relocated). Verify no unintended platform classes or duplicate shared API classes in artifacts.

Document `docs/README.md`, `component-template.md`, `context.md`, `placeholders.md`, `molang.md`, `dictionary.md`, `localization.md`, `gaml.md`, `gson.md`, `platforms.md`, and packaging/limitations where appropriate. Root README must include module coordinates, build commands and a runnable end-to-end example. Keep Javadoc English, describe actual contracts and support limits. Prefer executable README examples as tests. Run `./gradlew clean test check build javadoc` (or Windows wrapper), publication metadata tasks and local artifact smoke checks. Record exact commands/results and any environmental blocker; do not claim unexecuted tests passed. Keep AGENTS.md aligned with intentional contract changes.

## 12. Implementation order and definition of done

1. Inspect existing project, verify dependencies and establish module/build structure.
2. Core API, Context, MiniMessage and placeholder scanner/registry; static and dynamic render tests.
3. Dictionary, localization and shared render session with cycle/expansion safeguards.
4. MoLang parser/runtime integration and isolation tests.
5. Optional gaml/Gson definition and template deserializers with parity and generic binding tests.
6. Bukkit/Velocity entry points and optional PlaceholderAPI hookup.
7. Documentation, publication metadata, artifact smoke tests and final review.

Deliver functioning implementations, not API stubs, TODO placeholders or only an implementation plan. Do not add unrelated Kotlin DSL, streaming serialization, plugin distribution or new scripting languages. Any necessary adjustment to this spec must preserve the intended contract and be documented with concrete reasons. Final report in Korean: implemented APIs, usage examples, dependency/version choices, tests/builds with actual results, deviations, compatibility and remaining limitations.

### Selected build contracts

Use the Gradle version catalog and the buildSrc precompiled convention plugin. Compile the Bukkit module with Java 25 for Paper 26.3. Use JDK 25 targeting Java 21 for the other modules because MochaFloats 6.3.0 publishes Java 21 variants. Keep MochaFloats external at runtime. Reject bracket placeholders in MiniMessage tag arguments, including hover text. Scalar MoLang expressions have a 256-character input limit.

Reference implementations: [Adventure](https://github.com/PaperMC/adventure), [MochaFloats](https://github.com/PlayerAnimationLibrary/mochafloats), [gaml](https://github.com/toxicity188/gaml), [Gson](https://github.com/google/gson), [PlaceholderAPI](https://github.com/PlaceholderAPI/PlaceholderAPI).

CI verifies MIT headers, the build, and local consumers. Published binary, sources, and Javadoc JARs carry the MIT license and NOTICE. Stable GitHub Releases must match `project_version` in `gradle.properties` to publish signed artifacts to Maven Central and GitHub Packages.

### Numeric rendering

Expose the standard DecimalFormat default `#,##0.##` through `Lexel.DEFAULT_NUMBER_FORMAT` and expose the immutable snapshot through `Lexel.numberFormat()`. A null Builder pattern disables the engine default. Null definitions and translations inherit. Apply patterns in order from the engine through the current definition and its selected translation. Source-backed dictionary entries inherit the caller's active pattern and can override it. A numeric placeholder can override the local pattern with a top-level `|format="pattern"` suffix.

Validate Builder patterns during configuration and definition, translation, and placeholder patterns during compilation. Clone compiled formatter prototypes for each render and use symbols from the resolved player locale or `Locale.ROOT`. Reject non-finite numbers even when formatting is disabled. Preserve BigInteger and BigDecimal precision and use a Float's shortest decimal to avoid widened-double digits. Format typed numbers at insertion. Bind definitions through gaml and Gson records with `number-format` as the serialized field at both levels.
