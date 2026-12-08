# #0002 Lexel lacks CI, remote publication configuration, and MIT licensing at the initial commit.

- 2026-12-08T14:04:10Z `issue`: Lexel lacks CI, remote publication configuration, and MIT licensing at the initial commit. [buildSrc/src/main/kotlin/lexel.library.gradle.kts]
- 2026-12-08T14:13:36Z `attempt`: Added gaml-style Actions and signed Maven publishing. Clean build, both consumer modes, MIT checks on 42 sources, and local publication pass. (worked)
- 2026-12-08T14:13:39Z `fix`: Verified clean Gradle build, Gradle and POM consumers, MIT terms in all 15 JARs, and 25 signatures. Release task dry runs and the version guard pass.
