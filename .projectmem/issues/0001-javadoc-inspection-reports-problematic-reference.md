# #0001 Javadoc inspection reports problematic references or empty paths; Molang.compile has duplicate @throws and no @return.

- 2026-12-08T13:48:33Z `issue`: Javadoc inspection reports problematic references or empty paths; Molang.compile has duplicate @throws and no @return. [core/src/main/java/io/github/toxicity188/lexel/Molang.java]
- 2026-12-08T13:51:59Z `attempt`: Consolidated package Javadoc before the nullability annotation, removed blank snippet separators, and fixed example and MoLang tags. IDEA found zero Java documentation warnings after rescanning. (worked)
- 2026-12-08T13:52:06Z `fix`: IDEA rescanned 34 Java source files and found zero Javadoc warnings after fixing 12 dangling comments and 56 ignored blank lines. Offline Gradle javadoc and test passed (13 tests). [core/src/main/java/io/github/toxicity188/lexel/package-info.java]
