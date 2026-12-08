# packaging

Modules publish under io.github.toxicity188.lexel with artifact names lexel-core, lexel-bukkit, lexel-velocity, lexel-gaml and lexel-gson. Platform libraries must be supplied by the host. MochaFloats is a runtime dependency and is not embedded. Supply its repository https://repo.redlance.org/public and a compatible Adventure runtime. Java 21 is required by the selected MochaFloats runtime. Gradle uses JDK 25. The Bukkit module targets Java 25 for Paper 26.3. Other modules target Java 21.

After generating Maven artifacts and metadata, run the isolated consumer from the root:

```sh
./gradlew build generatePomFileForMavenPublication generateMetadataFileForMavenPublication
./gradlew -p verification/consumer run
```

The consumer copies the generated files into a private build directory. It resolves lexel-gson and its transitive lexel-core dependency by Maven coordinates. No publication task runs.
