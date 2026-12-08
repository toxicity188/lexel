# #0005 IntelliJ flags LexelGaml's null guard as implied by negated instanceof, but removing it breaks omitted lang.

- 2026-12-08T14:16:01Z `issue`: IntelliJ flags LexelGaml's null guard as implied by negated instanceof, but removing it breaks omitted lang. [gaml/src/main/java/io/github/toxicity188/lexel/gaml/LexelGaml.java:48]
- 2026-12-08T14:16:50Z `attempt`: Use explicit pattern switch cases for missing and YAML null lang. IntelliJ reports zero problems, and gaml regression tests pass. (worked)
- 2026-12-08T14:16:53Z `fix`: Handle omitted and explicit null lang via distinct switch cases. IDEA reports zero problems. Tests verify omitted, explicit null, and invalid scalar lang.
