# projectmem - lexel

_Last updated: 2026-12-08_

## Project purpose
Lexel builds Adventure components from MiniMessage, context placeholders, dictionaries and MoLang expressions. Compile reusable templates before rendering for a player.

## Recent issues
- [DONE] #0001 Javadoc inspection reports problematic references or empty paths; Molang.compile has duplicate @throws and no @return. [core/src/main/java/io/github/toxicity188/lexel/Molang.java] (fixed)

## Decisions
- Target Java 21 bytecode. MochaFloats runtime 6.3.0 and both checked 6.2.x releases publish JVM 21 variants. Keep parser/runtime external to Lexel artifacts. [gradle/libs.versions.toml]
- Paper 26.3.build.+ resolves to a JVM 25 API; compile lexel-bukkit for Java 25 while keeping core, Velocity 3.5.0-SNAPSHOT and binders on Java 21. [bukkit/build.gradle.kts]

## Notes
- Expanded Javadoc across all five modules with 1.0.0 tags, record components, and docs-based examples. JDK Javadoc passed with -Werror for all modules. All 56 snippets compiled; 48 non-platform snippets ran successfully. [core/src/main/java/io/github/toxicity188/lexel/Lexel.java]

## Key files
- `6.3.0`
- `6.2.x`
- `26.3.build`
- `3.5.0`
- `1.0.0`
- `Molang.compile`

## Open questions
- None logged yet.
