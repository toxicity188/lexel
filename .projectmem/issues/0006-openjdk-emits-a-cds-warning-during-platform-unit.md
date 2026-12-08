# #0006 OpenJDK emits a CDS warning during platform unit tests; identify the bootstrap classpath append and scope the fix to its source.

- 2026-12-08T14:37:29Z `issue`: OpenJDK emits a CDS warning during platform unit tests; identify the bootstrap classpath append and scope the fix to its source. [velocity/build.gradle.kts]
- 2026-12-08T14:44:26Z `attempt`: Use the proxy mock maker for Velocity; start Mockito as an agent and disable CDS only for Bukkit test JVMs that need static mocks. [bukkit/build.gradle.kts] (worked)
- 2026-12-08T14:48:04Z `fix`: Velocity uses Mockito's interface-only proxy maker; Bukkit starts Mockito as a Java agent and disables CDS in both test tasks. Two forced clean offline Gradle 9.9.3 builds on HEAD plus these edits passed with no Mockito/CDS warning, and the second reused configuration cache. [bukkit/build.gradle.kts]
