# #0004 Signed local publication fails because plainJavadocJar and javadocJar share the same output.

- 2026-12-08T14:11:00Z `issue`: Signed local publication fails because plainJavadocJar and javadocJar share the same output. [buildSrc/src/main/kotlin/lexel.library.gradle.kts]
- 2026-12-08T14:11:53Z `attempt`: Use Gradle Java component Javadoc and sources variants and disable Vanniktech duplicate artifact tasks. Local publication signed all 25 artifacts. (worked)
- 2026-12-08T14:11:56Z `fix`: Use only the Java component Javadoc variant. Signed publishToMavenLocal succeeds for five modules, and GPG verifies all 25 signatures.
