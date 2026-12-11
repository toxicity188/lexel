# #0009 IDEA flags redundant null guards before YamlNull checks and nullable input to the LexelGaml definition serializer.

- 2026-12-11T04:15:48Z `issue`: IDEA flags redundant null guards before YamlNull checks and nullable input to the LexelGaml definition serializer. [gaml/src/main/java/io/github/toxicity188/lexel/gaml/LexelGaml.java:86]
- 2026-12-11T04:16:36Z `attempt`: Use explicit null and YamlNull switch cases and serialize a null definition as YamlNull in LexelGaml. (worked)
- 2026-12-11T04:16:40Z `fix`: IntelliJ IDEA rescan of LexelGaml reports zero findings. Gradle 9.9.4 :gaml:test and :gaml:javadoc pass.
