# #0011 VelocityLexel.register used unnamed lambda parameters, which fail to compile with --release 21.

- 2026-12-13T10:46:10Z `issue`: VelocityLexel.register used unnamed lambda parameters, which fail to compile with --release 21.
- 2026-12-13T10:47:04Z `attempt`: Named the Velocity lambda parameters to match the Java 21 target. (worked)
- 2026-12-13T10:47:07Z `fix`: Velocity compiles under --release 21. :core:test :bukkit:check :velocity:test passed, including withoutPapi and registration conflicts.
