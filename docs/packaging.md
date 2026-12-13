# packaging

Modules publish under io.github.toxicity188.lexel with artifact names lexel-core, lexel-bukkit, lexel-velocity, lexel-gaml and lexel-gson. Platform libraries must be supplied by the host. MochaFloats is a runtime dependency and is not embedded. Supply its repository https://repo.redlance.org/public and a compatible Adventure runtime. Java 21 is required by the selected MochaFloats runtime. Gradle uses JDK 25. The Bukkit module targets Java 25 for Paper 26.3. Other modules target Java 21.


## Choose dependencies

Use the modules your application calls. Both binders and both platform adapters expose core transitively. For example, an application that reads YAML and renders for Paper players can declare these dependencies in Gradle Kotlin DSL.

```kotlin
dependencies {
    implementation("io.github.toxicity188.lexel:lexel-gaml:1.1.0")
    implementation("io.github.toxicity188.lexel:lexel-bukkit:1.1.0")
}
```

Match the artifact version to your release. Configure Maven Central for published Lexel artifacts and the RedLance repository for MochaFloats. Use the platform's normal dependency setup for its API. For application code and input files, see [YAML binding](gaml.md) and [platform adapters](platforms.md).

## Local artifact verification

After generating Maven artifacts and metadata, run the isolated consumer from the root:

```sh
./gradlew build generatePomFileForMavenPublication generateMetadataFileForMavenPublication
./gradlew -p verification/consumer run
./gradlew -p verification/consumer run -PpomOnly
```

The consumer copies the generated files into a private build directory. It resolves both binders and their transitive core dependency by Maven coordinates. It checks nested templates with host adapters, composition and numeric rendering. No publication task runs.

## CI and releases

CI checks Java license headers, runs tests, builds JARs and Javadoc, and tests the local consumer with Gradle Module Metadata and with Maven POMs alone. Run `./gradlew applyLicenses` to apply headers.

Set `project_version` in `gradle.properties` before tagging a release. The tag must match the stable version exactly, for example `1.0.0`. Publishing the GitHub Release triggers the signed publication of all five modules to Maven Central and GitHub Packages.

Configure GitHub Actions secrets `MAVEN_CENTRAL_USERNAME`, `MAVEN_CENTRAL_PASSWORD`, `SIGNING_KEY` (ASCII-armored PGP private key), and `SIGNING_PASSWORD`. The Central account needs permission to publish under `io.github.toxicity188.lexel` or its parent namespace. GitHub Packages uses the workflow's `GITHUB_TOKEN`.

Each binary, sources, and Javadoc JAR includes `META-INF/LICENSE.md` and `META-INF/NOTICE`.
