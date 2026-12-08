# #0003 Clean Gradle CI run fails gaml BindingTest.genericFields on the cached gaml 1.0.0 dependency.

- 2026-12-08T14:08:09Z `issue`: Clean Gradle CI run fails gaml BindingTest.genericFields on the cached gaml 1.0.0 dependency. [gaml/src/test/java/io/github/toxicity188/lexel/gaml/BindingTest.java:28]
- 2026-12-08T14:10:02Z `attempt`: Treat missing YAML lang like explicit null. Gradle clean test passes, including BindingTest.genericFields. [gaml/src/main/java/io/github/toxicity188/lexel/gaml/LexelGaml.java:48] (worked)
- 2026-12-08T14:10:06Z `fix`: Accept absent lang in gaml mappings. BindingTest.genericFields and the full Gradle build pass. [gaml/src/main/java/io/github/toxicity188/lexel/gaml/LexelGaml.java:48]
