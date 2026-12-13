# projectmem - lexel

_Last updated: 2026-12-13_

## Project purpose
Lexel builds Adventure components from MiniMessage, context placeholders, dictionaries and MoLang expressions. Compile reusable templates before rendering for a player.

## Recent issues
- [DONE] #0012 Javadoc reports no main description on Context.size() and Context.isEmpty(). (fixed)
- [DONE] #0011 VelocityLexel.register used unnamed lambda parameters, which fail to compile with --release 21. (fixed)
- [DONE] #0010 LexelGaml and LexelGson template deserializers bypass host ComponentDefinition adapters. (fixed)
- [DONE] #0009 IDEA flags redundant null guards before YamlNull checks and nullable input to the LexelGaml definition serializer. [gaml/src/main/java/io/github/toxicity188/lexel/gaml/LexelGaml.java:86] (fixed)
- [DONE] #0008 Clean parallel Gradle verification intermittently fails Bukkit PapiTest with NoClassDefFoundError; inspect the missing class and the test task classpaths. [bukkit/src/test/java/io/github/toxicity188/lexel/bukkit/PapiTest.java:31] (fixed)
- [DONE] #0007 PapiHook wraps PlaceholderAPI string output. Migrate to the Component overload provided by PlaceholderAPI 2.12.3. [bukkit/src/main/java/io/github/toxicity188/lexel/bukkit/PapiHook.java:32] (fixed)
- [DONE] #0006 OpenJDK emits a CDS warning during platform unit tests; identify the bootstrap classpath append and scope the fix to its source. [velocity/build.gradle.kts] (fixed)
- [DONE] #0005 IntelliJ flags LexelGaml's null guard as implied by negated instanceof, but removing it breaks omitted lang. [gaml/src/main/java/io/github/toxicity188/lexel/gaml/LexelGaml.java:48] (fixed)
- [DONE] #0004 Signed local publication fails because plainJavadocJar and javadocJar share the same output. [buildSrc/src/main/kotlin/lexel.library.gradle.kts] (fixed)
- [DONE] #0003 Clean Gradle CI run fails gaml BindingTest.genericFields on the cached gaml 1.0.0 dependency. [gaml/src/test/java/io/github/toxicity188/lexel/gaml/BindingTest.java:28] (fixed)
- ...and 2 older fixed issues not shown (`pjm search`, or `get_issue(issue_id)` via MCP)

## Decisions
- Target Java 21 bytecode. MochaFloats runtime 6.3.0 and both checked 6.2.x releases publish JVM 21 variants. Keep parser/runtime external to Lexel artifacts. [gradle/libs.versions.toml]
- Paper 26.3.build.+ resolves to a JVM 25 API; compile lexel-bukkit for Java 25 while keeping core, Velocity 3.5.0-SNAPSHOT and binders on Java 21. [bukkit/build.gradle.kts]
- Apply DecimalFormat patterns to typed numbers at render time. Selected translations override their definition, dictionary descendants inherit the active pattern, and the builder supplies the top-level default. Use the resolved player locale or Locale.ROOT.
- Use module-local annotated wire records for bidirectional definition binding. Default to #,##0.##, with builder null disabling the global default. Inline numeric |format="…" overrides inherited patterns. Clone validated root DecimalFormat prototypes per render and apply locale symbols.
- Refactor: refactor: clean code style [bukkit/src/main/java/io/github/toxicity188/lexel/bukkit/BukkitLexel.java]
- Refactor: refactor: buildin placeholders [buildSrc/src/main/kotlin/lexel.library.gradle.kts]
- Stage normalized placeholder and query batches before updating LexelBuilder. Platform defaults use the same registration path and install locale only after successful validation. [core/src/main/java/io/github/toxicity188/lexel/LexelBuilder.java]

## Notes
- Expanded Javadoc across all five modules with 1.0.0 tags, record components, and docs-based examples. JDK Javadoc passed with -Werror for all modules. All 56 snippets compiled; 48 non-platform snippets ran successfully. [core/src/main/java/io/github/toxicity188/lexel/Lexel.java]
- The API guide links complete YAML and JSON binder examples with equivalent dictionary and nested message inputs. Compiled all 10 Java examples against local artifacts and verified both binders render the same Korean text and yellow greeting. [docs/README.md]
- Number format verification: Gradle 9.9.4 clean test check build javadoc passed with 18 test executions. NumberFormatTest and BindingTest cover precision, inheritance, locale and concurrent rendering. Publication metadata and both Gradle and POM-only local consumers passed. [core/src/test/java/io/github/toxicity188/lexel/NumberFormatTest.java]
- New feature: feat: initial number format [bukkit/src/main/java/io/github/toxicity188/lexel/bukkit/BukkitLexel.java]
- Verified number format defaults, inline overrides, and YAML/JSON record binding with 22 test executions on Gradle 9.9.4. Both packaged binder artifacts passed the independent consumer using Gradle metadata and POM-only metadata. A Java 25 repeated formatter create-and-format microcheck measured... [core/src/main/java/io/github/toxicity188/lexel/NumberPattern.java]
- Centralized reserved placeholder identifiers in BuiltinPlaceholders and exposed Lexel.DEFAULT_NUMBER_FORMAT. LexelGaml delegates required value and structure checks to gaml and retains local strict unknown-field and string checks. Gradle 9.9.4 clean build, Javadoc, 23 test executions, and both...
- Verified 1.1.0 builder registration, context operations, composition, and host definition adapters. Offline clean build, Javadoc, 35 test executions, 15 JAR audits, and clean Gradle metadata and POM-only consumers passed. Paper, PAPI and Velocity use mocks. [verification/consumer/src/main/java/Example.java]

## Key files
- `6.3.0`
- `6.2.x`
- `26.3.build`
- `3.5.0`
- `1.0.0`
- `Molang.compile`
- `BindingTest.genericFields`
- `2.12.3`
- `9.9.3`
- `bukkit/src/main/java/io/github/toxicity188/lexel/bukkit/BukkitLexel.java`
- `AGENTS.md`
- `bukkit/build.gradle.kts`
- `bukkit/src/main/java/io/github/toxicity188/lexel/bukkit/PapiHook.java`
- `bukkit/src/test/java/io/github/toxicity188/lexel/bukkit/PapiTest.java`
- `docs/platforms.md`
- `gradle.properties`
- `velocity/src/test/resources/mockito-extensions/org.mockito.plugins.MockMaker`
- `.projectmem/issues/0006-openjdk-emits-a-cds-warning-during-platform-unit.md`
- `.projectmem/issues/0007-papihook-wraps-placeholderapi-string-output-migr.md`
- `Locale.ROOT`

## Open questions
- None logged yet.
